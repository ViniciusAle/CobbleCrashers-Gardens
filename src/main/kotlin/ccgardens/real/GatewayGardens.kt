package ccgardens.real

import ccclient.api.GardensGateway
import ccclient.block.CropBlock
import ccclient.block.CropBlockEntity
import ccclient.registry.GardensRegistry
import ccgardens.config.ConfigMulches
import ccgardens.config.ConfigMutacoes
import ccgardens.nucleo.EfeitoMulch
import ccgardens.nucleo.EventoSorteavel
import ccgardens.nucleo.SorteioEventos
import ccgardens.nucleo.Mulches
import ccgardens.nucleo.RegrasCrescimento
import ccgardens.config.Crop
import ccgardens.config.TipoEvento
import ccgardens.nucleo.DefMutacao
import ccgardens.nucleo.FonteMut
import ccgardens.nucleo.Mutacoes
import ccgardens.nucleo.Vizinhanca
import ccgardens.nucleo.Vizinho
import ccgardens.nucleo.RegrasMutacao
import ccgardens.nucleo.VisualMut
import ccclient.block.Visual
import ccgardens.config.Geral
import ccgardens.nucleo.Ajuda
import ccgardens.nucleo.Avanco
import ccgardens.nucleo.EstadoAjuda
import ccgardens.nucleo.Hidratacao
import ccgardens.nucleo.NivelAgua
import ccgardens.nucleo.Niveis
import ccgardens.nucleo.Estrelas
import ccgardens.nucleo.Planta
import ccgardens.nucleo.PosicaoPlanta
import ccgardens.nucleo.Relogio
import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.InteractionResult
import java.util.UUID
import net.minecraft.world.item.HoeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.ItemLore
import net.minecraft.core.component.DataComponents
import ccclient.block.Agua
import ccgardens.nucleo.DefRegador
import ccgardens.nucleo.Regadores
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.sounds.SoundEvents
import net.minecraft.sounds.SoundSource
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.FarmBlock
import net.minecraft.world.level.block.state.BlockState
import net.neoforged.neoforge.common.util.FakePlayer

/**
 * As regras do jardim na parte 1: plantar e colher trigo, e fazer a planta crescer por timestamp. O ccclient so
 * entrega os cliques; tudo e revalidado aqui. Roda sempre na thread do servidor.
 */
class GatewayGardens(
    private val crops: () -> Map<String, Crop>,
    private val geral: () -> Geral,
    private val niveis: () -> Niveis,
    private val perfis: PerfisSalvo,
    private val relogio: Relogio,
    private val indice: IndiceSalvo,
    private val mut: () -> ConfigMutacoes,
    private val historico: HistoricoSalvo,
    private val mulches: () -> ConfigMulches,
    private val indices: IndexSalvo,
    private val indexCfg: () -> ccgardens.config.ConfigIndex,
    private val flores: () -> ccgardens.flores.ConfigFlores = { ccgardens.flores.ConfigFlores.VAZIA },
    private val rede: ccgardens.rede.RedeJogador = ccgardens.rede.RedeJogador(ccgardens.rede.RepositorioRedeNulo),
) : GardensGateway {
    /** Esquece o polen de quem saiu do jogo. */
    fun saiu(jogador: UUID) { polenNaMao.remove(jogador) }

    /** O polen que cada jogador carrega (id da flor de origem). Vale ate usar, trocar de flor ou sair do jogo. */
    private val polenNaMao = HashMap<UUID, String>()

    /** Impulso temporario das chances de mutacao (comando de admin). */
    val impulso = ccgardens.nucleo.ImpulsoChance()
    /** Eventos ligados por comando de admin. */
    val forcados = ccgardens.nucleo.EventosForcados()

    fun idsEventos(): List<String> = mut().eventos.eventos.map { it.id }

    fun eventosTexto(): String {
        val agora = relogio.agora()
        val ativos = ativosAntes
        val f = forcados.status(agora)
        return idsEventos().joinToString("\n") { id ->
            val forc = if (id in f) " (forçado" + (f[id]?.let { " por mais ${it / 60_000} min" } ?: " até parar") + ")" else ""
            "$id: " + (if (id in ativos) "ATIVO" else "parado") + forc
        }
    }


    override fun plant(player: ServerPlayer, level: ServerLevel, clicked: BlockPos, face: Direction, hand: InteractionHand, crop: String): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val cfg = crops()[crop] ?: return negar(player, "Esta planta está desativada na configuração.")
        if (face != Direction.UP) return InteractionResult.PASS
        val outra = if (hand == InteractionHand.MAIN_HAND) InteractionHand.OFF_HAND else InteractionHand.MAIN_HAND
        if (player.getItemInHand(outra).item !is HoeItem) return negar(player, "Segure uma enxada na outra mão para plantar.")
        if (!level.getBlockState(clicked).`is`(Blocks.FARMLAND)) return negar(player, "Só dá para plantar em terra arada.")
        val onde = clicked.above()
        if (!level.getBlockState(onde).isAir) return negar(player, "O espaço da planta precisa estar livre.")
        if (cfg.precisaEspacoAcima && !level.getBlockState(onde.above()).isAir) return negar(player, "Esta planta é alta: deixe o bloco de cima livre.")
        if (!player.mayInteract(level, clicked) || !player.mayUseItemAt(onde, face, player.getItemInHand(hand))) return InteractionResult.FAIL
        podarIndice(level, player)
        val limite = niveis().limite(nivelDe(player.uuid))
        if (!indice.indice.temVaga(player.uuid, limite)) return negar(player, "Você já tem $limite plantas ativas (limite do seu nível).")

        val bloco = GardensRegistry.CROP_BLOCKS[cfg.id]?.get() ?: return negar(player, "Planta desconhecida: ${cfg.id}.")
        level.setBlock(onde, bloco.defaultBlockState(), 3)
        val be = level.getBlockEntity(onde) as? CropBlockEntity ?: run { level.removeBlock(onde, false); return InteractionResult.FAIL }
        val agora = relogio.agora()
        val planta = Planta(cfg.id, player.uuid, plantadoEm = agora, ultimaAtualizacao = agora, ultimaRolagem = agora)
        be.dados = PlantaNbt.escrever(planta)
        indice.indice.adicionar(player.uuid, pos(level, onde)); indice.setDirty()
        if (!player.isCreative) player.getItemInHand(hand).shrink(1)
        // planta nova esta seca: o bloco nasce com agua=ok, entao ja ajusta (senao o icone da gota so aparece no proximo tick, que nao e agendado sem agua)
        atualizarVisual(level, onde, level.getBlockState(onde), planta, cfg)
        agendar(level, onde, bloco, planta, cfg)
        return InteractionResult.SUCCESS
    }

    override fun harvest(player: ServerPlayer, level: ServerLevel, pos: BlockPos, state: BlockState, hand: InteractionHand): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val naMao = player.getItemInHand(hand)
        mulchDe(naMao)?.let { return aplicarMulch(player, level, pos, naMao, it) }
        if (naMao.item is net.minecraft.world.item.ShovelItem) return retirarMulch(player, level, pos)
        val temEnxada = player.mainHandItem.item is HoeItem || player.offhandItem.item is HoeItem
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        val florDef = flores().flores[planta.crop]
        if (!temEnxada && (florDef == null || !naMao.isEmpty)) return InteractionResult.PASS   // polinizar so com a mao vazia
        val cfg = crops()[planta.crop] ?: return negar(player, "Esta planta está desativada na configuração.")
        if (planta.dono != player.uuid) return negar(player, "Esta planta é de outro jogador.")
        if (!temEnxada) return polinizar(player, level, pos, be, planta, cfg, florDef!!)

        val agora = aplicarMutacoes(level, pos, Avanco.avancar(planta, relogio.agora(), regrasDe(cfg, planta)))
        if (agora != planta) be.dados = PlantaNbt.escrever(agora)
        val mutacoesDaColheita = agora.mutacoes
        if (Avanco.estagio(agora, regrasDe(cfg, agora)) < 2) return negar(player, "Ainda não está madura.")

        val colheita = GardensRegistry.HARVESTS[cfg.id]?.get() ?: return InteractionResult.FAIL
        val item = ItemStack(colheita)
        val nivelAntes = nivelDe(player.uuid)
        val estrelas = Estrelas.sortear(nivelAntes, niveis().estrelas, level.random.nextDouble(), efeito(agora)?.estrelasMult ?: 1.0)
        item.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("crop", cfg.id); putInt("estrelas", estrelas)
            put("mutacoes", net.minecraft.nbt.ListTag().also { l -> mutacoesDaColheita.sorted().forEach { l.add(net.minecraft.nbt.StringTag.valueOf(it)) } })
        }))
        item.set(DataComponents.ITEM_NAME, Component.literal(nome(cfg.id)))
        item.set(DataComponents.LORE, ItemLore(listaLore(estrelas, mutacoesDaColheita)))
        val sementeId = florDef?.let { ccgardens.flores.Polinizacao.semente(flores(), cfg.id, agora.polinizadaPor, level.random.nextDouble()) }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3) // onRemove -> removed(): tira do indice
        if (!player.inventory.add(item)) player.drop(item, false)   // cheio: cai aos pes, nunca some
        if (sementeId != null) GardensRegistry.SEEDS[sementeId]?.get()?.let { s ->
            val semente = ItemStack(s)
            if (!player.inventory.add(semente)) player.drop(semente, false)
            if (sementeId != cfg.id) player.sendSystemMessage(Component.literal("§d[Flores] §eSemente híbrida: ${nome(sementeId)}!"))
        }
        if (estrelas == 3) level.sendParticles(ParticleTypes.END_ROD, pos.x + 0.5, pos.y + 0.8, pos.z + 0.5, 14, 0.3, 0.4, 0.3, 0.02)
        val xp = (efeito(agora)?.let { Mulches.xp(cfg.xpColheita, it, mulches().tetoXp) } ?: cfg.xpColheita) * estrelas
        val r = perfis.perfis.adicionarXp(player.uuid, xp, niveis()); perfis.setDirty() ; rede.somarXp(player.uuid, xp)
        registrarIndex(player, cfg.id, mutacoesDaColheita)
        val msg = if (r.nivelDepois > r.nivelAntes) "+$xp XP. Você subiu para o nível ${r.nivelDepois}! Limite: ${niveis().limite(r.nivelDepois)} plantas." else "+$xp XP"
        player.displayClientMessage(Component.literal(msg), true)
        return InteractionResult.SUCCESS
    }

    /** Mao vazia numa flor: coleta polen (se tiver) ou usa o polen que carrega para polinizar esta flor. */
    private fun polinizar(player: ServerPlayer, level: ServerLevel, pos: BlockPos, be: CropBlockEntity, planta: Planta, cfg: Crop, def: ccgardens.flores.DefFlor): InteractionResult {
        val agoraT = relogio.agora()
        val atual = Avanco.avancar(planta, agoraT, regrasDe(cfg, planta))
        if (atual != planta) be.dados = PlantaNbt.escrever(atual)
        if (Avanco.estagio(atual, regrasDe(cfg, atual)) < 2) return negar(player, "A flor ainda não abriu.")
        val carregado = polenNaMao[player.uuid]
        val topo = net.minecraft.world.phys.Vec3(pos.x + 0.5, pos.y + 0.9, pos.z + 0.5)
        if (carregado == null) {
            if (!ccgardens.flores.Polinizacao.polenPronto(atual, def, agoraT, true)) {
                val s = (ccgardens.flores.Polinizacao.faltaPolenMs(atual, def, agoraT) + 999) / 1000
                return negar(player, "Sem pólen agora. Volte em ${s / 60}:${"%02d".format(s % 60)}.")
            }
            val nova = ccgardens.flores.Polinizacao.coletar(atual, agoraT)
            polenNaMao[player.uuid] = atual.crop
            level.sendParticles(ParticleTypes.HAPPY_VILLAGER, topo.x, topo.y, topo.z, 8, 0.25, 0.2, 0.25, 0.0)
            level.playSound(null, pos, SoundEvents.BEEHIVE_EXIT, SoundSource.PLAYERS, 0.6f, 1.4f)
            if (ccgardens.flores.Polinizacao.murchou(nova, def)) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3)
                player.displayClientMessage(Component.literal("§ePólen de ${nome(atual.crop)} coletado. A flor murchou (${def.usosMax} coletas)."), true)
            } else {
                be.dados = PlantaNbt.escrever(nova)
                player.displayClientMessage(Component.literal("§ePólen de ${nome(atual.crop)} coletado (${nova.polenUsos}/${def.usosMax}). Use em outra flor."), true)
            }
            return InteractionResult.SUCCESS
        }
        when (ccgardens.flores.Polinizacao.podePolinizar(flores(), carregado, atual)) {
            ccgardens.flores.PolinizacaoErro.MESMA_FLOR -> return negar(player, "Esta é a mesma flor do pólen. Procure outra espécie.")
            ccgardens.flores.PolinizacaoErro.NAO_CRUZA -> return negar(player, "${nome(carregado)} e ${nome(atual.crop)} não se cruzam.")
            ccgardens.flores.PolinizacaoErro.JA_POLINIZADA -> return negar(player, "Esta flor já foi polinizada.")
            null -> {}
        }
        be.dados = PlantaNbt.escrever(ccgardens.flores.Polinizacao.polinizar(atual, carregado))
        polenNaMao.remove(player.uuid)
        level.sendParticles(ParticleTypes.HEART, topo.x, topo.y, topo.z, 5, 0.25, 0.2, 0.25, 0.0)
        level.playSound(null, pos, SoundEvents.BEEHIVE_ENTER, SoundSource.PLAYERS, 0.6f, 1.2f)
        val xp = flores().xpCruzamento
        if (xp > 0) { perfis.perfis.adicionarXp(player.uuid, xp, niveis()); perfis.setDirty(); rede.somarXp(player.uuid, xp) }
        player.displayClientMessage(Component.literal("§dPolinizada com pólen de ${nome(carregado)}!" + if (xp > 0) " §7(+$xp XP)" else ""), true)
        return InteractionResult.SUCCESS
    }

    /** Anota a colheita no Index do jogador; mutacao nova na colecao rende XP de descoberta e um aviso. */
    private fun registrarIndex(player: ServerPlayer, crop: String, mutacoes: Set<String>) {
        val novas = indices.estado.registrar(player.uuid, crop, mutacoes)
        if (novas.isEmpty()) return
        indices.setDirty(); rede.descobrir(player.uuid, novas)
        val novasMut = novas.map { it.substringAfter('|') }.filter { it != ccgardens.nucleo.Index.NORMAL }
        val xp = novasMut.size * indexCfg().xpDescoberta
        if (xp > 0) { perfis.perfis.adicionarXp(player.uuid, xp, niveis()); perfis.setDirty(); rede.somarXp(player.uuid, xp) }
        val nomes = novas.map { n -> val c = n.substringAfter('|'); nome(crop) + if (c == ccgardens.nucleo.Index.NORMAL) "" else " (${mapaMut()[c]?.nome ?: c})" }
        player.sendSystemMessage(Component.literal("§6[Index] §eDescoberta nova: ${nomes.joinToString(", ")}" + if (xp > 0) " §7(+$xp XP)" else ""))
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f)
    }

    /** Ids e nomes das mutacoes (so as que ainda existem na config). */
    private fun mapaMut(): Map<String, DefMutacao> = mut().mutacoes.associateBy { it.id }

    fun listaLore(estrelas: Int, ids: Set<String>): List<Component> {
        val linhas = mutableListOf<Component>(Component.literal("Qualidade: " + "★".repeat(estrelas)))
        val nomes = ids.sorted().mapNotNull { mapaMut()[it]?.nome }
        if (nomes.isNotEmpty()) linhas += Component.literal("Mutações: " + nomes.joinToString(", "))
        return linhas
    }

    /** Para devolver itens da venda: o lore a partir do texto de mutacoes (ids separados por virgula). */
    fun listaLore2(estrelas: Int, mut: String): List<Component> = listaLore(estrelas, mut.split(",").filter { it.isNotEmpty() }.toSet())

    /** Chance por rolagem = chance da mutacao x (1 + bonus da ajuda dos vizinhos); chuva so com ceu aberto; evento so no Overworld. */
    private fun fatorChance(level: ServerLevel, pos: BlockPos, p: Planta): (DefMutacao) -> Double = { m ->
        val tipo = m.evento?.let { id -> mut().eventos.eventos.firstOrNull { it.id == id }?.tipo }
        when {
            m.fonte == FonteMut.EVENTO && level.dimension() != net.minecraft.world.level.Level.OVERWORLD -> 0.0
            tipo == TipoEvento.CHUVA && !level.canSeeSky(pos.above()) -> 0.0
            else -> impulso.fator(relogio.agora()) * (1.0 + (if (p.bonusAjuda) geral().ajudaBonusPercent / 100.0 else 0.0)) * Mulches.fatorMutacao(efeitoSorteado(p, level), m)
        }
    }

    // --- mulches
    private fun efeito(p: Planta): EfeitoMulch? = p.mulch?.let { mulches().efeitos[it] }

    /** Como [efeito], mas o `surprise` vira peat, sandy ou coarse, sorteado a cada checagem. */
    private fun efeitoSorteado(p: Planta, level: ServerLevel): EfeitoMulch? =
        if (p.mulch == "surprise") mulches().efeitos[Mulches.sorteioSurpresa(level.random.nextDouble())] else efeito(p)

    /** As regras da planta: as do crop, com a velocidade e a duracao da agua do mulch (se houver). */
    private fun regrasDe(cfg: Crop, p: Planta): RegrasCrescimento {
        val base = cfg.regras()
        val e = efeito(p) ?: return base
        return base.copy(velocidade = e.velocidade, duracaoAguaMs = (base.duracaoAguaMs * e.aguaMult).toLong().coerceAtLeast(1))
    }

    /** O id da variante (ex.: "growth") se [s] e um mulch configurado, senao null. */
    private fun mulchDe(s: ItemStack): String? {
        if (s.isEmpty) return null
        val chave = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.item).toString()
        return mulches().efeitos.keys.firstOrNull { mulches().padraoItem.replace("{id}", it) == chave }
    }

    private fun aplicarMulch(player: ServerPlayer, level: ServerLevel, pos: BlockPos, pilha: ItemStack, mulch: String): InteractionResult {
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        val cfg = crops()[planta.crop] ?: return negar(player, "Esta planta está desativada na configuração.")
        if (planta.dono != player.uuid) return negar(player, "Esta planta é de outro jogador.")
        if (planta.mulch != null) return negar(player, "Esta planta já tem mulch. Use uma pá para retirar.")
        val agora = Avanco.avancar(planta, relogio.agora(), regrasDe(cfg, planta))
        if (Avanco.estagio(agora, regrasDe(cfg, agora)) >= 2) return negar(player, "A planta já está madura: o mulch não ajudaria mais.")
        val nova = agora.copy(mulch = mulch)
        be.dados = PlantaNbt.escrever(nova)
        if (!player.isCreative) pilha.shrink(1)
        atualizarVisual(level, pos, level.getBlockState(pos), nova, cfg)
        agendar(level, pos, level.getBlockState(pos).block as CropBlock, nova, cfg)
        level.playSound(null, pos, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 0.8f, 1.0f)
        player.displayClientMessage(Component.literal("Mulch aplicado (${mulch}) até a colheita."), true)
        return InteractionResult.SUCCESS
    }

    private fun retirarMulch(player: ServerPlayer, level: ServerLevel, pos: BlockPos): InteractionResult {
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        if (planta.mulch == null) return InteractionResult.PASS
        if (planta.dono != player.uuid) return negar(player, "Esta planta é de outro jogador.")
        val cfg = crops()[planta.crop] ?: return InteractionResult.PASS
        val agora = Avanco.avancar(planta, relogio.agora(), regrasDe(cfg, planta))   // ate agora vale o mulch
        val nova = agora.copy(mulch = null)
        be.dados = PlantaNbt.escrever(nova)
        atualizarVisual(level, pos, level.getBlockState(pos), nova, cfg)
        agendar(level, pos, level.getBlockState(pos).block as CropBlock, nova, cfg)
        player.displayClientMessage(Component.literal("Mulch retirado (não volta)."), true)
        return InteractionResult.SUCCESS
    }

    /** Roda as rolagens de mutacao pendentes (tempo com agua e janelas de evento) e devolve a planta com as novas. */
    private fun aplicarMutacoes(level: ServerLevel, pos: BlockPos, p: Planta): Planta {
        val m = mut()
        if (m.mutacoes.isEmpty()) return p
        val r = Mutacoes.rolar(p, relogio.agora(), RegrasMutacao(m.eventos.intervaloMs, m.eventos.maxRolagens, m.mutacoes), historico.historico, fatorChance(level, pos, p), condicaoProx(level, pos, p)) { level.random.nextDouble() }
        if (r.novas.isNotEmpty()) {
            val dourado = r.novas.any { id -> m.mutacoes.firstOrNull { it.id == id }?.visual == VisualMut.DOURADO }
            level.sendParticles(if (dourado) ParticleTypes.WAX_ON else ParticleTypes.HAPPY_VILLAGER, pos.x + 0.5, pos.y + 0.9, pos.z + 0.5, if (dourado) 20 else 10, 0.35, 0.4, 0.35, 0.0)
        }
        return if (r.novas.isEmpty() && r.ultimaRolagem == p.ultimaRolagem) p else p.copy(mutacoes = p.mutacoes + r.novas, ultimaRolagem = r.ultimaRolagem)
    }

    /**
     * Se a vizinhanca (grade 3x3, mesma altura, so chunks carregados) atende cada mutacao de proximidade. Roda no mesmo tick
     * da planta: so le os 8 blocos em volta, nao varre o mundo. So vale com a propria planta madura e regada.
     */
    private fun condicaoProx(level: ServerLevel, pos: BlockPos, p: Planta): (DefMutacao) -> Boolean {
        val cfg = crops()[p.crop]
        val agora = relogio.agora()
        if (cfg == null || p.aguaAte <= agora || Avanco.estagio(p, regrasDe(cfg, p)) < 2) return { false }
        val vizinhos by lazy {
            Vizinhanca.DESLOCAMENTOS.map { (dx, dz) ->
                val q = pos.offset(dx, 0, dz)
                if (!level.isLoaded(q) || level.getBlockState(q).block !is CropBlock) return@map null
                val v = (level.getBlockEntity(q) as? CropBlockEntity)?.let { PlantaNbt.ler(it.dados) } ?: return@map null
                val c = crops()[v.crop] ?: return@map null
                val rv = regrasDe(c, v)
                Vizinho(v.crop, v.aguaAte > agora && Avanco.estagio(Avanco.avancar(v, agora, rv), rv) >= 2)
            }
        }
        val nivel by lazy { nivelDe(p.dono) }
        return { m -> m.fonte != FonteMut.PROXIMIDADE || Vizinhanca.atende(m, p.crop, vizinhos, nivel) }
    }

    /** Quais eventos estao ativos agora (so o Overworld importa). Onda de calor: sorteada por dia de jogo, igual para todos. */
    /** Os eventos rodando agora: os sorteados (cada um dura o que a config manda) e os ligados por comando. */
    private fun eventosAtivos(server: net.minecraft.server.MinecraftServer): Set<String> {
        val agora = relogio.agora()
        val ev = mut().eventos
        val sorteados = sorteio.checar(agora, ev.eventos.map { EventoSorteavel(it.id, it.chance, it.duracaoMs) }, forcados.ativos(agora)) { server.overworld().random.nextDouble() }
        for (e in sorteados) {
            forcados.forcar(e.id, e.duracaoMs, agora)
            val nome = ev.eventos.firstOrNull { it.id == e.id }?.nome ?: e.id
            server.playerList.broadcastSystemMessage(Component.literal("§6[Jardinagem] §eEvento: $nome! Dura ${e.duracaoMs / 60_000} min."), false)
        }
        return forcados.ativos(agora).filter { id -> ev.eventos.any { it.id == id } }.toSet()
    }

    private var sorteio = SorteioEventos(mut().eventos.checagemMs)

    private var ativosAntes: Set<String> = emptySet()

    /** Os eventos da ultima varredura, para a API publica. */
    fun eventosAgora(): Set<String> = ativosAntes
    private var servidorAtual: net.minecraft.server.MinecraftServer? = null
    private var ciclosHud = 0

    override fun tick(level: ServerLevel, pos: BlockPos, state: BlockState) {
        val bloco = state.block as? CropBlock ?: return
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return
        val planta = PlantaNbt.ler(be.dados) ?: return
        val cfg = crops()[planta.crop] ?: return
        val regras = regrasDe(cfg, planta)
        val nova = aplicarMutacoes(level, pos, Avanco.avancar(planta, relogio.agora(), regras))
        if (nova != planta) be.dados = PlantaNbt.escrever(nova)
        // cura o indice se a planta chegou por fora (WorldEdit, comando) ou o indice se perdeu
        val p = pos(level, pos)
        if (indice.indice.donoDe(p) != nova.dono) { indice.indice.adicionar(nova.dono, p); indice.setDirty() }
        atualizarVisual(level, pos, state, nova, cfg)
        agendar(level, pos, bloco, nova, cfg)
    }

    /**
     * Rede de seguranca: uma vez por segundo passa por todas as plantas do indice que estao em chunk carregado e roda o
     * mesmo `tick`. Assim o crescimento nao depende de um unico tick agendado (que o jogo descarta se ja houver outro no mesmo
     * bloco ou se o chunk mexer). O tempo continua vindo de timestamp; isto so garante que alguem olhe a planta.
     */
    fun varrer(server: net.minecraft.server.MinecraftServer) {
        servidorAtual = server
        val ativos = eventosAtivos(server)
        if (ativos == ativosAntes && ativos.isNotEmpty() && ++ciclosHud >= 15) { ciclosHud = 0; ccclient.net.GardenNet.eventsAll(listaEventos(ativos)) }   // reenvia o tempo restante a cada ~15 s
        if (ativos != ativosAntes) {
            ciclosHud = 0
            ativosAntes = ativos
            ccclient.net.GardenNet.eventsAll(listaEventos(ativos))
            historico.historico.atualizar(relogio.agora(), ativos)
            historico.historico.podar(relogio.agora() - 7L * 24 * 3600 * 1000)
            historico.setDirty()
        }
        val t0 = System.nanoTime(); var total = 0
        for ((_, p) in indice.indice.entradas()) {
            val nivel = server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(p.dimensao))) ?: continue
            val bp = BlockPos.of(p.pos)
            if (!nivel.isLoaded(bp)) continue
            val estado = nivel.getBlockState(bp)
            if (estado.block is CropBlock) { tick(nivel, bp, estado); total++ }
        }
        registrarVarredura(System.nanoTime() - t0, total)
    }

    private var ultimaNs = 0L; private var maxNs = 0L; private var ultimoTotal = 0; private var somaNs = 0L; private var varreduras = 0L
    private fun registrarVarredura(ns: Long, total: Int) { ultimaNs = ns; ultimoTotal = total; if (ns > maxNs) maxNs = ns; somaNs += ns; varreduras++ }

    /** Custo da varredura de cada segundo (so conta as plantas em chunk carregado). Passar de ~10 ms de media aos 2.000 plantas ja pesa no tick. */
    fun desempenhoTexto(): String {
        if (varreduras == 0L) return "Ainda nao houve varredura."
        fun ms(ns: Long) = "%.2f".format(ns / 1_000_000.0)
        return "Varredura: ${ultimoTotal} plantas ativas, ultima ${ms(ultimaNs)} ms, media ${ms(somaNs / varreduras)} ms, maxima ${ms(maxNs)} ms (${varreduras} varreduras)."
    }

    override fun removed(level: ServerLevel, pos: BlockPos) {
        if (indice.indice.remover(pos(level, pos)) != null) indice.setDirty()
    }

    /** O tier do regador pelo tipo do item (a capacidade e a area vem do geral.json, nunca do custom_data). */
    private fun tierDe(item: net.minecraft.world.item.Item): String? = when (item) {
        GardensRegistry.WATERING_CAN.get() -> "brass"
        GardensRegistry.WATERING_CAN_IRON.get() -> "iron"
        GardensRegistry.WATERING_CAN_GOLD.get() -> "gold"
        GardensRegistry.WATERING_CAN_DIAMOND.get() -> "diamond"
        else -> null
    }

    private fun defRegador(lata: ItemStack): DefRegador? = tierDe(lata.item)?.let { geral().regadores[it] ?: Regadores.padroes()[it] }

    private enum class Rega { REGADA, CHEIA, INVALIDA }

    /** Rega a planta de [pos] se for uma planta valida que precisa de agua; quem rega e [player] (a regra dos ajudantes vale planta a planta). */
    private fun regarUma(player: ServerPlayer, level: ServerLevel, pos: BlockPos, agora: Long): Rega {
        val state = level.getBlockState(pos)
        val bloco = state.block as? CropBlock ?: return Rega.INVALIDA
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return Rega.INVALIDA
        val planta0 = PlantaNbt.ler(be.dados) ?: return Rega.INVALIDA
        val cfg = crops()[planta0.crop] ?: return Rega.INVALIDA
        val regras = regrasDe(cfg, planta0)
        val planta = Avanco.avancar(planta0, agora, regras)
        val antes = Hidratacao.nivel(planta.aguaAte, agora, regras.duracaoAguaMs)
        if (antes >= Hidratacao.MAXIMO) return Rega.CHEIA
        val ajuda = Ajuda.registrar(EstadoAjuda(planta.ajudantes, planta.bonusAjuda), planta.dono, player.uuid, antes, nivelDe(player.uuid), geral().regrasAjuda())
        val nova = Hidratacao.regar(planta, agora, regras.duracaoAguaMs).copy(ajudantes = ajuda.ajudantes, bonusAjuda = ajuda.bonus)
        be.dados = PlantaNbt.escrever(nova)
        atualizarVisual(level, pos, state, nova, cfg)
        agendar(level, pos, bloco, nova, cfg)
        level.sendParticles(ParticleTypes.SPLASH, pos.x + 0.5, pos.y + 0.8, pos.z + 0.5, 12, 0.3, 0.3, 0.3, 0.0)
        if (ajuda.bonus && !planta.bonusAjuda) player.displayClientMessage(Component.literal("Ajuda dos vizinhos completa: a planta ganhou um bônus!"), true)
        return Rega.REGADA
    }

    override fun water(player: ServerPlayer, level: ServerLevel, pos: BlockPos, state: BlockState, hand: InteractionHand): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val lata = player.getItemInHand(hand)
        val def = defRegador(lata) ?: return InteractionResult.PASS
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta0 = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        crops()[planta0.crop] ?: return negar(player, "Esta planta está desativada na configuração.")
        var carga = minOf(cargaDe(lata), def.capacidade)
        if (carga <= 0 && !player.isCreative) return negar(player, "Regador vazio: clique numa fonte de água para encher.")

        val agora = relogio.agora()
        val dir = player.direction
        var regadas = 0; var semAgua = 0; var cheias = 0
        for ((ox, oz) in Regadores.deslocamentos(def.area, dir.stepX, dir.stepZ)) {
            val alvo = pos.offset(ox, 0, oz)
            if (carga <= 0 && !player.isCreative) {
                // sem agua: so conta as que ainda precisariam, para avisar
                if (precisaAgua(level, alvo, agora)) semAgua++
                continue
            }
            when (regarUma(player, level, alvo, agora)) {
                Rega.REGADA -> { regadas++; if (!player.isCreative) carga-- }
                Rega.CHEIA -> cheias++
                Rega.INVALIDA -> {}
            }
        }
        if (regadas == 0) return negar(player, if (cheias > 0) "Esta planta já está bem regada." else "Não há planta para regar aqui.")
        if (!player.isCreative) guardarCarga(lata, carga, def.capacidade)
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.4f, 1.3f)
        if (semAgua > 0) player.displayClientMessage(Component.literal("Acabou a água: regou $regadas e faltaram $semAgua. Encha o regador numa fonte."), true)
        return InteractionResult.SUCCESS
    }

    /** True se em [pos] ha uma planta valida que ainda aceitaria agua. */
    private fun precisaAgua(level: ServerLevel, pos: BlockPos, agora: Long): Boolean {
        if (level.getBlockState(pos).block !is CropBlock) return false
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return false
        val p0 = PlantaNbt.ler(be.dados) ?: return false
        val cfg = crops()[p0.crop] ?: return false
        val regras = regrasDe(cfg, p0)
        return Hidratacao.nivel(Avanco.avancar(p0, agora, regras).aguaAte, agora, regras.duracaoAguaMs) < Hidratacao.MAXIMO
    }

    override fun refill(player: ServerPlayer, level: ServerLevel, hand: InteractionHand, source: BlockPos): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val lata = player.getItemInHand(hand)
        val def = defRegador(lata) ?: return InteractionResult.PASS
        val fluido = level.getFluidState(source)
        if (!fluido.isSource || !fluido.`is`(net.minecraft.tags.FluidTags.WATER)) return InteractionResult.PASS
        if (!player.mayInteract(level, source)) return InteractionResult.FAIL
        val cap = def.capacidade
        if (cargaDe(lata) >= cap) return negar(player, "O regador já está cheio.")
        guardarCarga(lata, cap, cap)
        level.playSound(null, source, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8f, 1.2f)
        return InteractionResult.SUCCESS
    }

    // --- perfil e manutencao
    /** Os buffs do nivel (limite e chance de estrelas) em texto, para o Perfil. */
    fun buffs(nivel: Int): List<String> = ccgardens.nucleo.Buffs.linhas(nivel, niveis())

    fun nivelDe(jogador: UUID): Int = niveis().situacao(perfis.perfis.xp(jogador)).nivel

    /** Nivel, XP e plantas de [jogador], para a tela. xpProximo = 0 no nivel maximo. */
    fun resumo(jogador: UUID): ResumoJardim {
        val n = niveis()
        val s = n.situacao(perfis.perfis.xp(jogador))
        return ResumoJardim(s.nivel, s.xpNoNivel, s.xpParaProximo ?: 0L, indice.indice.contar(jogador), n.limite(s.nivel))
    }

    /** Os eventos ativos no formato do HUD do cliente. */
    fun listaEventos(ativos: Set<String>): List<ccclient.api.gardens.GardenEvent> {
        val forc = forcados.status(relogio.agora())
        return mut().eventos.eventos.filter { it.id in ativos }.take(ccclient.api.gardens.GardenLimits.EVENTS).map { e ->
            ccclient.api.gardens.GardenEvent(e.id.take(32), e.nome.take(64), e.tipo.json, forc[e.id] ?: -1)
        }
    }

    fun enviarEventos(p: ServerPlayer) = ccclient.net.GardenNet.events(p, listaEventos(ativosAntes))

    /** O holograma de [pos] para [player]: null se nao e planta, esta longe ou o mundo nao esta carregado. */
    private fun extrasFlor(p: Planta, estagio: Int): List<String> {
        val def = flores().flores[p.crop] ?: return emptyList()
        val out = ArrayList<String>()
        if (estagio >= 2) {
            val agoraT = relogio.agora()
            out += if (ccgardens.flores.Polinizacao.polenPronto(p, def, agoraT, true)) "§ePólen: pronto (!)" else { val s = (ccgardens.flores.Polinizacao.faltaPolenMs(p, def, agoraT) + 999) / 1000; "Pólen em: ${s / 60}:${"%02d".format(s % 60)}" }
            out += "Coletas: ${p.polenUsos}/${def.usosMax}"
        }
        if (p.polinizadaPor != null) out += "§dPolinizada com ${nome(p.polinizadaPor)}"
        return out
    }

    fun descrever(player: ServerPlayer, pos: BlockPos): List<String>? {
        val level = player.serverLevel()
        if (player.distanceToSqr(pos.x + 0.5, pos.y + 0.5, pos.z + 0.5) > 8.0 * 8.0 || !level.isLoaded(pos)) return null
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return null
        val planta = PlantaNbt.ler(be.dados) ?: return null
        val cfg = crops()[planta.crop] ?: return null
        val regras = regrasDe(cfg, planta)
        val agora = Avanco.avancar(planta, relogio.agora(), regras)
        val estagio = Avanco.estagio(agora, regras)
        val nivel = Hidratacao.nivel(agora.aguaAte, agora.ultimaAtualizacao, regras.duracaoAguaMs)
        val falta = if (estagio >= 2) 0L else if (regras.exigeAgua && nivel <= 0) null
            else Math.ceil((regras.crescimentoMs - agora.crescimentoMs) / regras.velocidade).toLong()
        val donoNome = level.server.profileCache?.get(planta.dono)?.map { it.name }?.orElse(null) ?: "?"
        val defs = mapaMut()
        return ccgardens.nucleo.Holograma.linhas(
            ccgardens.config.Exemplos.nomeDe(planta.crop), donoNome, estagio, nivel, regras.exigeAgua, falta,
            planta.mutacoes.sorted().map { defs[it]?.nome ?: it }, planta.mulch, extrasFlor(agora, estagio),
        )
    }

    fun indexDescobrirTudo(j: UUID) { indices.estado.descobrirTudo(j, crops().keys, mut().mutacoes.map { it.id }); indices.setDirty(); rede.descobrir(j, indices.estado.descobertas(j)) }
    fun indexResetar(j: UUID) { indices.estado.resetar(j); indices.setDirty(); rede.resetarIndex(j) }

    fun forcarEvento(id: String, minutos: Int?) = forcados.substituir(id, minutos?.let { it * 60_000L }, relogio.agora())

    fun impulsoDefinir(mult: Double, minutos: Int?) = impulso.definir(mult, minutos?.let { it * 60_000L }, relogio.agora())

    fun impulsoTexto(): String {
        val agora = relogio.agora()
        if (!impulso.ativo(agora)) return "Chance das mutações: normal (x1)."
        val f = impulso.fator(agora)
        val resta = impulso.restanteMs(agora)
        return "Chance das mutações multiplicada por ${"%.1f".format(f)}" + (resta?.let { " por mais ${it / 60_000} min ${(it / 1000) % 60} s." } ?: " até ser resetada (/jardinagem mutacoes chance resetar).")
    }

    /** As linhas do `/jardinagem perfil`. */
    fun perfilTexto(jogador: UUID): List<String> {
        val n = niveis()
        val s = n.situacao(perfis.perfis.xp(jogador))
        val (c2, c3) = Estrelas.chances(s.nivel, n.estrelas)
        val linhas = mutableListOf<String>()
        linhas += "Nível ${s.nivel}" + (s.xpParaProximo?.let { " - ${s.xpNoNivel}/$it XP" } ?: " (máximo)")
        linhas += "Plantas ativas: ${indice.indice.contar(jogador)}/${n.limite(s.nivel)}"
        linhas += "Chance de 2 estrelas: ${"%.1f".format(c2 * 100)}%   3 estrelas: ${"%.1f".format(c3 * 100)}%"
        s.xpParaProximo?.let { linhas += "Próximo nível (${s.nivel + 1}): limite de ${n.limite(s.nivel + 1)} plantas" }
        return linhas
    }

    /** Confere o indice de [jogador] com o mundo: tira o que sumiu (so em chunk carregado). Devolve um resumo. */
    fun recontar(server: net.minecraft.server.MinecraftServer, jogador: UUID): String {
        var removidas = 0; var descarregadas = 0
        for (p in indice.indice.posicoes(jogador)) {
            val nivel = server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, net.minecraft.resources.ResourceLocation.parse(p.dimensao)))
            val bp = BlockPos.of(p.pos)
            if (nivel == null) { indice.indice.remover(p); removidas++; continue }
            if (!nivel.isLoaded(bp)) { descarregadas++; continue }
            val dono = (nivel.getBlockEntity(bp) as? CropBlockEntity)?.let { PlantaNbt.ler(it.dados)?.dono }
            if (nivel.getBlockState(bp).block !is CropBlock || dono != jogador) { indice.indice.remover(p); removidas++ }
        }
        indice.setDirty()
        return "Plantas ativas: ${indice.indice.contar(jogador)} ($removidas removidas do índice, $descarregadas em chunks descarregados, não conferidas)."
    }

    fun darXp(jogador: UUID, xp: Long) { perfis.perfis.adicionarXp(jogador, xp, niveis()); perfis.setDirty(); rede.somarXp(jogador, xp) }

    /** O progresso que o banco da rede tem deste jogador vale mais que o local (ele pode ter jogado em outro realm). Thread do servidor. */
    fun aplicarRede(jogador: UUID, p: ccgardens.rede.PerfilRede) {
        perfis.perfis.definir(jogador, p.xp); perfis.setDirty()
        indices.estado.carregar(jogador, p.descobertas, p.resgatados); indices.setDirty()
    }

    // --- apoio
    private fun cargaDe(lata: ItemStack): Int = lata.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("agua")

    /** Grava a carga e a capacidade no custom_data (a barra do item no ccclient le daqui) e a linha de lore. */
    private fun guardarCarga(lata: ItemStack, carga: Int, capacidade: Int) {
        CustomData.update(DataComponents.CUSTOM_DATA, lata) { it.putInt("agua", carga); it.putInt("capacidade", capacidade) }
        lata.set(DataComponents.LORE, ItemLore(listOf(Component.literal("Água: $carga/$capacidade"))))
    }

    /** Idade e agua do bloco (e a umidade do solo embaixo) a partir dos dados; so escreve no mundo se algo mudou. */
    private fun atualizarVisual(level: ServerLevel, pos: BlockPos, state: BlockState, planta: Planta, cfg: Crop) {
        val agora = relogio.agora()
        val regras = regrasDe(cfg, planta)
        val estagio = Avanco.estagio(planta, regras)
        val nivel = Hidratacao.nivel(planta.aguaAte, agora, regras.duracaoAguaMs)
        val agua = when (Hidratacao.exibicao(nivel)) { NivelAgua.OK -> Agua.OK; NivelAgua.BAIXA -> Agua.BAIXA; NivelAgua.SECA -> Agua.SECA }
        val ap = Mutacoes.aparencia(planta.mutacoes, mapaMut())
        val visual = when (ap.visual) { VisualMut.NENHUM -> Visual.NORMAL; VisualMut.DOURADO -> Visual.DOURADO; VisualMut.ESTRANHO -> Visual.ESTRANHO }
        val polen = flores().flores[planta.crop]?.let { ccgardens.flores.Polinizacao.polenPronto(planta, it, agora, estagio >= 2) } ?: false
        if (estagio != state.getValue(CropBlock.AGE) || agua != state.getValue(CropBlock.AGUA) || ap.gigante != state.getValue(CropBlock.GIGANTE) || visual != state.getValue(CropBlock.VISUAL) || polen != state.getValue(CropBlock.POLEN))
            level.setBlock(pos, state.setValue(CropBlock.AGE, estagio).setValue(CropBlock.AGUA, agua).setValue(CropBlock.GIGANTE, ap.gigante).setValue(CropBlock.VISUAL, visual).setValue(CropBlock.POLEN, polen), 3)
        // o solo escurece com a agua (o farmland vanilla mostra a umidade de 0 a 7)
        val solo = level.getBlockState(pos.below())
        if (solo.`is`(Blocks.FARMLAND)) {
            val umidade = (nivel * 7 / Hidratacao.MAXIMO)
            if (solo.getValue(FarmBlock.MOISTURE) != umidade) level.setBlock(pos.below(), solo.setValue(FarmBlock.MOISTURE, umidade), 2)
        }
    }

    private fun pos(level: ServerLevel, p: BlockPos) = PosicaoPlanta(level.dimension().location().toString(), p.asLong())

    /** Tira do indice as plantas deste dono que estao em chunk carregado e ja nao existem (explosao, comando). */
    private fun podarIndice(level: ServerLevel, player: ServerPlayer) {
        for (p in indice.indice.posicoes(player.uuid)) {
            if (p.dimensao != level.dimension().location().toString()) continue
            val bp = BlockPos.of(p.pos)
            if (level.isLoaded(bp) && level.getBlockState(bp).block !is CropBlock) { indice.indice.remover(p); indice.setDirty() }
        }
    }

    private fun agendar(level: ServerLevel, pos: BlockPos, bloco: CropBlock, planta: Planta, cfg: Crop) {
        val faltaMs = Avanco.proximaTransicaoMs(planta, regrasDe(cfg, planta)) ?: return
        val ticks = (faltaMs / 50 + 2).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
        level.scheduleTick(pos, bloco, ticks)
    }

    private fun negar(player: ServerPlayer, msg: String): InteractionResult {
        player.displayClientMessage(Component.literal(msg), true)
        return InteractionResult.CONSUME
    }

    private fun nome(id: String) = ccgardens.config.Exemplos.nomeDe(id)


}

/** O que a tela Perfil mostra. */
data class ResumoJardim(val nivel: Int, val xp: Long, val xpProximo: Long, val plantas: Int, val limite: Int)
