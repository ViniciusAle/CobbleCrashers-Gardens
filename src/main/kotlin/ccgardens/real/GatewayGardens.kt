package ccgardens.real

import ccclient.api.GardensGateway
import ccclient.block.CropBlock
import ccclient.block.CropBlockEntity
import ccclient.registry.GardensRegistry
import ccgardens.config.Crop
import ccgardens.config.Geral
import ccgardens.nucleo.Ajuda
import ccgardens.nucleo.Avanco
import ccgardens.nucleo.EstadoAjuda
import ccgardens.nucleo.Hidratacao
import ccgardens.nucleo.NivelAgua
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
import net.minecraft.world.item.HoeItem
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData
import net.minecraft.world.item.component.ItemLore
import net.minecraft.core.component.DataComponents
import ccclient.block.Agua
import ccclient.item.WateringCanItem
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
    private val relogio: Relogio,
    private val indice: IndiceSalvo,
) : GardensGateway {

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
        if (!indice.indice.temVaga(player.uuid, LIMITE_INICIAL)) return negar(player, "Você já tem $LIMITE_INICIAL plantas ativas.")

        val bloco = GardensRegistry.CROP_BLOCKS[cfg.id]?.get() ?: return negar(player, "Planta desconhecida: ${cfg.id}.")
        level.setBlock(onde, bloco.defaultBlockState(), 3)
        val be = level.getBlockEntity(onde) as? CropBlockEntity ?: run { level.removeBlock(onde, false); return InteractionResult.FAIL }
        val agora = relogio.agora()
        val planta = Planta(cfg.id, player.uuid, plantadoEm = agora, ultimaAtualizacao = agora)
        be.dados = PlantaNbt.escrever(planta)
        indice.indice.adicionar(player.uuid, pos(level, onde)); indice.setDirty()
        if (!player.isCreative) player.getItemInHand(hand).shrink(1)
        agendar(level, onde, bloco, planta, cfg)
        return InteractionResult.SUCCESS
    }

    override fun harvest(player: ServerPlayer, level: ServerLevel, pos: BlockPos, state: BlockState, hand: InteractionHand): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        if (player.mainHandItem.item !is HoeItem && player.offhandItem.item !is HoeItem) return InteractionResult.PASS
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        val cfg = crops()[planta.crop] ?: return negar(player, "Esta planta está desativada na configuração.")
        if (planta.dono != player.uuid) return negar(player, "Esta planta é de outro jogador.")

        val agora = Avanco.avancar(planta, relogio.agora(), cfg.regras())
        if (agora != planta) be.dados = PlantaNbt.escrever(agora)
        if (Avanco.estagio(agora, cfg.regras()) < 2) return negar(player, "Ainda não está madura.")

        val colheita = GardensRegistry.HARVESTS[cfg.id]?.get() ?: return InteractionResult.FAIL
        val item = ItemStack(colheita)
        if (player.inventory.getSlotWithRemainingSpace(item) < 0 && player.inventory.freeSlot < 0) return negar(player, "Inventário cheio.")
        item.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("crop", cfg.id); putInt("estrelas", 1); put("mutacoes", net.minecraft.nbt.ListTag())
        }))
        item.set(DataComponents.ITEM_NAME, Component.literal(nome(cfg.id)))
        item.set(DataComponents.LORE, ItemLore(listOf(Component.literal("Colheita - 1 estrela"))))
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3) // onRemove -> removed(): tira do indice
        player.inventory.add(item)
        return InteractionResult.SUCCESS
    }

    override fun tick(level: ServerLevel, pos: BlockPos, state: BlockState) {
        val bloco = state.block as? CropBlock ?: return
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return
        val planta = PlantaNbt.ler(be.dados) ?: return
        val cfg = crops()[planta.crop] ?: return
        val regras = cfg.regras()
        val nova = Avanco.avancar(planta, relogio.agora(), regras)
        if (nova != planta) be.dados = PlantaNbt.escrever(nova)
        // cura o indice se a planta chegou por fora (WorldEdit, comando) ou o indice se perdeu
        val p = pos(level, pos)
        if (indice.indice.donoDe(p) != nova.dono) { indice.indice.adicionar(nova.dono, p); indice.setDirty() }
        atualizarVisual(level, pos, state, nova, cfg)
        agendar(level, pos, bloco, nova, cfg)
    }

    override fun removed(level: ServerLevel, pos: BlockPos) {
        if (indice.indice.remover(pos(level, pos)) != null) indice.setDirty()
    }

    override fun water(player: ServerPlayer, level: ServerLevel, pos: BlockPos, state: BlockState, hand: InteractionHand): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val lata = player.getItemInHand(hand)
        if (lata.item !is WateringCanItem) return InteractionResult.PASS
        val be = level.getBlockEntity(pos) as? CropBlockEntity ?: return InteractionResult.PASS
        val planta0 = PlantaNbt.ler(be.dados) ?: return InteractionResult.PASS
        val cfg = crops()[planta0.crop] ?: return negar(player, "Esta planta está desativada na configuração.")
        val carga = cargaDe(lata)
        if (carga <= 0) return negar(player, "Regador vazio: clique numa fonte de água para encher.")

        val agora = relogio.agora()
        val regras = cfg.regras()
        val planta = Avanco.avancar(planta0, agora, regras)
        val antes = Hidratacao.nivel(planta.aguaAte, agora, cfg.duracaoAguaMs)
        if (antes >= Hidratacao.MAXIMO) return negar(player, "Esta planta já está bem regada.")

        val ajuda = Ajuda.registrar(EstadoAjuda(planta.ajudantes, planta.bonusAjuda), planta.dono, player.uuid, antes, NIVEL_PROVISORIO, geral().regrasAjuda())
        val nova = Hidratacao.regar(planta, agora, cfg.duracaoAguaMs).copy(ajudantes = ajuda.ajudantes, bonusAjuda = ajuda.bonus)
        be.dados = PlantaNbt.escrever(nova)
        if (!player.isCreative) guardarCarga(lata, carga - 1, geral().regadorCapacidade)
        atualizarVisual(level, pos, state, nova, cfg)
        agendar(level, pos, state.block as CropBlock, nova, cfg)
        level.sendParticles(ParticleTypes.SPLASH, pos.x + 0.5, pos.y + 0.8, pos.z + 0.5, 12, 0.3, 0.3, 0.3, 0.0)
        level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 0.4f, 1.3f)
        if (ajuda.bonus && !planta.bonusAjuda) player.displayClientMessage(Component.literal("Ajuda dos vizinhos completa: a planta ganhou um bônus!"), true)
        return InteractionResult.SUCCESS
    }

    override fun refill(player: ServerPlayer, level: ServerLevel, hand: InteractionHand, source: BlockPos): InteractionResult {
        if (player is FakePlayer) return InteractionResult.FAIL
        val lata = player.getItemInHand(hand)
        if (lata.item !is WateringCanItem) return InteractionResult.PASS
        val fluido = level.getFluidState(source)
        if (!fluido.isSource || !fluido.`is`(net.minecraft.tags.FluidTags.WATER)) return InteractionResult.PASS
        if (!player.mayInteract(level, source)) return InteractionResult.FAIL
        val cap = geral().regadorCapacidade
        if (cargaDe(lata) >= cap) return negar(player, "O regador já está cheio.")
        guardarCarga(lata, cap, cap)
        level.playSound(null, source, SoundEvents.BUCKET_FILL, SoundSource.PLAYERS, 0.8f, 1.2f)
        return InteractionResult.SUCCESS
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
        val estagio = Avanco.estagio(planta, cfg.regras())
        val nivel = Hidratacao.nivel(planta.aguaAte, agora, cfg.duracaoAguaMs)
        val agua = when (Hidratacao.exibicao(nivel)) { NivelAgua.OK -> Agua.OK; NivelAgua.BAIXA -> Agua.BAIXA; NivelAgua.SECA -> Agua.SECA }
        if (estagio != state.getValue(CropBlock.AGE) || agua != state.getValue(CropBlock.AGUA))
            level.setBlock(pos, state.setValue(CropBlock.AGE, estagio).setValue(CropBlock.AGUA, agua), 3)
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
        val faltaMs = Avanco.proximaTransicaoMs(planta, cfg.regras()) ?: return
        val ticks = (faltaMs / 50 + 2).coerceIn(1, Int.MAX_VALUE.toLong()).toInt()
        level.scheduleTick(pos, bloco, ticks)
    }

    private fun negar(player: ServerPlayer, msg: String): InteractionResult {
        player.displayClientMessage(Component.literal(msg), true)
        return InteractionResult.CONSUME
    }

    private fun nome(id: String) = when (id) { "wheat" -> "Trigo"; else -> id }

    companion object {
        /** Limite de plantas ativas ate a parte 3 (niveis) trazer a tabela por nivel: o nivel 1 do GDD. */
        const val LIMITE_INICIAL = 5

        /** Nivel do jogador ate a parte 3 (niveis) existir: o minimo para a ajuda dos vizinhos valer. */
        const val NIVEL_PROVISORIO = 3
    }
}
