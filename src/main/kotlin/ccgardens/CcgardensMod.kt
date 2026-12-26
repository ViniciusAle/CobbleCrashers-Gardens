package ccgardens

import ccclient.api.GardensGateway
import ccclient.block.CropBlock
import ccclient.block.CropBlockEntity
import ccgardens.config.CarregadorCrops
import ccgardens.config.Crop
import ccgardens.config.Geral
import ccgardens.nucleo.Relogio
import ccgardens.comando.ComandoJardinagem
import ccgardens.nucleo.Niveis
import ccgardens.real.GatewayGardens
import ccgardens.real.ColheitaInventario
import ccgardens.real.TelaJardim
import ccgardens.venda.DiarioVendaArquivo
import ccgardens.venda.ServicoVenda
import ccecon.api.Ccecon
import ccclient.net.GardenScreenGateway
import net.neoforged.neoforge.event.entity.player.PlayerEvent
import ccgardens.real.PerfisSalvo
import ccgardens.real.IndiceSalvo
import ccgardens.real.PlantaNbt
import ccgardens.real.RelogioSalvo
import java.util.concurrent.TimeUnit
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.neoforged.fml.common.Mod
import net.neoforged.fml.loading.FMLPaths
import net.neoforged.neoforge.common.NeoForge
import net.neoforged.neoforge.event.RegisterCommandsEvent
import net.neoforged.neoforge.event.level.BlockEvent
import net.neoforged.neoforge.event.server.ServerStartingEvent
import net.neoforged.neoforge.event.server.ServerStoppedEvent
import net.neoforged.neoforge.event.server.ServerStoppingEvent
import net.neoforged.neoforge.event.tick.ServerTickEvent
import org.apache.logging.log4j.LogManager

/** Jardinagem e mutacoes da rede Cobble Crashers: so servidor. Os blocos e itens vivem no ccclient. */
@Mod(CcgardensMod.ID)
class CcgardensMod {
    companion object {
        const val ID = "ccgardens"
        val LOGGER = LogManager.getLogger(ID)
    }

    @Volatile private var crops: Map<String, Crop> = emptyMap()
    @Volatile private var geral: Geral = Geral()
    @Volatile private var niveis: Niveis = Niveis.padrao()
    @Volatile private var mulchConfig = ccgardens.config.ConfigMulches(ccgardens.nucleo.Mulches.padrao())
    @Volatile private var floresConfig = ccgardens.flores.ConfigFlores.VAZIA
    @Volatile private var feiraConfig = ccgardens.feira.ConfigFeira(600_000, 5, emptyList())
    @Volatile private var indexConfig = ccgardens.config.ConfigIndex(25, emptyList())
    @Volatile private var mutConfig = ccgardens.config.ConfigMutacoes(ccgardens.config.ConfigEventos(60_000, 100, emptyList()), emptyList())
    @Volatile private var gateway: GatewayGardens? = null
    @Volatile private var relogio: Relogio? = null
    @Volatile private var relogioSalvo: RelogioSalvo? = null
    @Volatile private var tela: TelaJardim? = null
    @Volatile private var venda: ServicoVenda? = null
    @Volatile private var feiraServico: ccgardens.feira.ServicoFeira? = null
    @Volatile private var indiceServico: ccgardens.indice.ServicoIndice? = null
    @Volatile private var servidor: MinecraftServer? = null
    @Volatile private var redeJogador: ccgardens.rede.RedeJogador? = null

    init {
        NeoForge.EVENT_BUS.addListener<ServerStartingEvent> { iniciar(it.server) }
        NeoForge.EVENT_BUS.addListener<ServerStoppingEvent> { batida() }
        NeoForge.EVENT_BUS.addListener<ServerStoppedEvent> { ccgardens.api.EventosJardim.fonte = { emptySet() }; relogio = null; relogioSalvo = null; gateway = null; tela = null; venda = null; feiraServico = null; servidor = null; indiceServico = null; GardensGateway.current = object : GardensGateway {}; GardenScreenGateway.current = object : GardenScreenGateway {} }
        NeoForge.EVENT_BUS.addListener<ServerTickEvent.Post> { if (it.server.tickCount % 1200 == 0) batida(); if (it.server.tickCount % 20 == 0) gateway?.varrer(it.server); if (it.server.tickCount % 100 == 0) { redeJogador?.reenviar(); feiraServico?.atualizar() } }
        NeoForge.EVENT_BUS.addListener<RegisterCommandsEvent> { ComandoJardinagem({ gateway }, { p -> tela?.abrir(p) != null }, { configViva.validar() }, { configViva.recarregar() }).registrar(it.dispatcher) }
        NeoForge.EVENT_BUS.addListener<BlockEvent.BreakEvent> { quebrar(it) }
        NeoForge.EVENT_BUS.addListener<PlayerEvent.PlayerLoggedOutEvent> { gateway?.saiu(it.entity.uuid) }
        NeoForge.EVENT_BUS.addListener<PlayerEvent.PlayerLoggedInEvent> { e ->
            val p = e.entity as? ServerPlayer ?: return@addListener
            gateway?.enviarEventos(p)
            redeJogador?.let { r -> r.carregar(p.uuid).thenAccept { pf -> if (pf != null && r.pendencias() == 0) p.server.execute { gateway?.aplicarRede(p.uuid, pf) } } }
            feiraServico?.entregarPendentes(p.uuid)
            venda?.retirarAvisos(p.uuid)?.forEach { p.sendSystemMessage(Component.literal(it)) }
        }
        LOGGER.info("ccgardens carregado")
    }

    private fun aplicarConfig(lidos: ccgardens.config.CropsCarregados) {
        crops = lidos.crops
        geral = lidos.geral
        niveis = lidos.niveis
        mutConfig = ccgardens.config.ConfigMutacoes(lidos.eventos, lidos.mutacoes)
        mulchConfig = lidos.mulches
        indexConfig = lidos.index
        feiraConfig = lidos.feira
        floresConfig = lidos.flores
    }

    /** `/jardinagem validar` e `recarregar`: a moeda de venda e a pasta de config so mudam reiniciando o servidor. */
    private val configViva = ccgardens.config.ConfigViva({ CarregadorCrops.carregar(FMLPaths.CONFIGDIR.get().resolve("jardinagem")) }, { aplicarConfig(it); LOGGER.info("config recarregada: {}", it.crops.keys) })

    private fun iniciar(server: MinecraftServer) {
        val raiz = FMLPaths.CONFIGDIR.get().resolve("jardinagem")
        val lidos = CarregadorCrops.carregar(raiz)
        lidos.erros.forEach { LOGGER.error("config invalida: {}", it) }
        aplicarConfig(lidos)
        LOGGER.info("crops carregados: {}", crops.keys)

        val armazem = server.overworld().dataStorage
        val salvoRelogio = armazem.computeIfAbsent(RelogioSalvo.FABRICA, RelogioSalvo.NOME)
        val r = Relogio(System::currentTimeMillis, salvoRelogio.desligado, salvoRelogio.visto)
        r.aoIniciarServidor()
        LOGGER.info("servidor ficou desligado {} s (descontado do tempo de jardim)", r.desligadoAcumulado / 1000)
        relogio = r; relogioSalvo = salvoRelogio
        batida()

        val indice = armazem.computeIfAbsent(IndiceSalvo.FABRICA, IndiceSalvo.NOME)
        val perfis = armazem.computeIfAbsent(PerfisSalvo.FABRICA, PerfisSalvo.NOME)
        val historico = armazem.computeIfAbsent(ccgardens.real.HistoricoSalvo.FABRICA, ccgardens.real.HistoricoSalvo.NOME)
        historico.agora = { r.agora() }
        val indices = armazem.computeIfAbsent(ccgardens.real.IndexSalvo.FABRICA, ccgardens.real.IndexSalvo.NOME)
        val rede = ccgardens.rede.RedeJogador(if (com.cobblecrashers.core.api.CrashersCoreApi.bancoDisponivel()) ccgardens.rede.RepositorioRedeMySql(ccgardens.rede.BancoRedeCore()) else ccgardens.rede.RepositorioRedeNulo) { e, n -> if (n == 1) LOGGER.warn("progresso nao chegou ao banco da rede; vai tentar de novo", e) }.also { redeJogador = it }
        if (com.cobblecrashers.core.api.CrashersCoreApi.bancoDisponivel()) try {
            rede.semear(perfis.perfis.todos(), indices.estado.jogadores().associateWith { indices.estado.descobertas(it) }, indices.estado.jogadores().associateWith { indices.estado.resgatados(it) }).get(15, TimeUnit.SECONDS)
        } catch (e: Exception) { LOGGER.error("nao deu para subir o progresso local ao banco da rede", e) }
        val redeOk = com.cobblecrashers.core.api.CrashersCoreApi.bancoDisponivel()
        val redeFeira = if (redeOk) ccgardens.rede.RedeFeira(ccgardens.rede.RepositorioFeiraMySql(ccgardens.rede.BancoRedeCore()), rede) else ccgardens.rede.RedeFeira.LOCAL
        val g = GatewayGardens({ crops }, { geral }, { niveis }, perfis, r, indice, { mutConfig }, historico, { mulchConfig }, indices, { indexConfig }, { floresConfig }, rede = rede)
        gateway = g
        GardensGateway.current = g
        ccgardens.api.EventosJardim.fonte = { g.eventosAgora() }

        servidor = server
        val eco = Ccecon.api()
        val colheita = ColheitaInventario({ servidor }, g::listaLore2)
        val diario = DiarioVendaArquivo(FMLPaths.GAMEDIR.get().resolve("ccgardens").resolve("vendas.jsonl"))
        val sv = ServicoVenda(eco, colheita, { k -> tela?.preco(k) }, geral.moedaVenda, System::currentTimeMillis, diario, { m ->
            LOGGER.error(m); servidor?.playerList?.players?.filter { it.hasPermissions(2) }?.forEach { it.sendSystemMessage(Component.literal(m)) }
        }, { server.execute(it) })
        sv.recuperar().forEach { LOGGER.warn("recuperacao de venda: {}", it) }
        venda = sv
        val si = ccgardens.indice.ServicoIndice(eco, geral.moedaVenda, { indexConfig.marcos }, indices.estado, { j -> tela?.percentualIndex(j) ?: 0 }, { j, marco -> entregarIndex(server, j, marco) }, { indices.setDirty(); armazem.save() }, { server.execute(it) }, { j, marco -> rede.resgatar(j, marco) })
        indiceServico = si
        val feiraSalva = armazem.computeIfAbsent(ccgardens.real.FeiraSalva.FABRICA, ccgardens.real.FeiraSalva.NOME)
        val fs = ccgardens.feira.ServicoFeira(eco, geral.moedaVenda, { feiraConfig }, { if (redeOk) 0L else server.overworld().seed }, if (redeOk) System::currentTimeMillis else r::agora, feiraSalva.estado, ccgardens.real.EntregaSementes { servidor }, { feiraSalva.setDirty(); armazem.save() }, { m ->
            LOGGER.error(m); servidor?.playerList?.players?.filter { it.hasPermissions(2) }?.forEach { it.sendSystemMessage(Component.literal(m)) }
        }, { server.execute(it) }, { com.cobblecrashers.core.api.CrashersCoreApi.serverId() }, redeFeira)
        fs.recuperar().forEach { LOGGER.warn("recuperacao da feira: {}", it) }
        feiraServico = fs
        val t = TelaJardim({ crops }, { mutConfig.mutacoes }, { geral }, g, colheita, sv, { p, moeda -> eco.saldo(p.uuid, moeda) }, { m -> eco.moeda(m)?.simbolo ?: m }, indices.estado, { indexConfig }, si, fs)
        tela = t
        GardenScreenGateway.current = t
    }

    /** Itens e comandos de um marco do Index (os coins ja foram pelo Eco). Jogador offline: so registra no log. */
    private fun entregarIndex(server: MinecraftServer, jogador: java.util.UUID, marco: ccgardens.nucleo.Marco) {
        val p = server.playerList.getPlayer(jogador)
        if (p == null) { LOGGER.warn("marco {}% do Index resgatado por {} offline: itens e comandos nao entregues", marco.percentual, jogador); return }
        for (r in marco.recompensas) when (r) {
            is ccgardens.nucleo.Recompensa.Item -> {
                val item = net.minecraft.resources.ResourceLocation.tryParse(r.id)?.let { net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(it).orElse(null) }
                if (item == null) { LOGGER.error("index.json: item desconhecido {}", r.id); continue }
                val pilha = net.minecraft.world.item.ItemStack(item, r.qtd)
                if (!p.inventory.add(pilha)) p.drop(pilha, false)
            }
            is ccgardens.nucleo.Recompensa.Comando -> server.commands.performPrefixedCommand(server.createCommandSourceStack(), r.texto.replace("{player}", p.gameProfile.name))
            is ccgardens.nucleo.Recompensa.Coins -> {}
        }
        p.sendSystemMessage(Component.literal("§6[Index] §eMarco de ${marco.percentual}% resgatado! Parabéns!"))
    }

    private fun batida() {
        val r = relogio ?: return
        val s = relogioSalvo ?: return
        r.batida()
        s.desligado = r.desligadoAcumulado; s.visto = r.visto; s.setDirty()
    }

    /** Quebrar: so o dono (e nunca solta nada: o bloco nao tem loot table). Plantas sem dono (comando) quebram livremente. */
    private fun quebrar(ev: BlockEvent.BreakEvent) {
        if (ev.state.block !is CropBlock) return
        val level = ev.level as? ServerLevel ?: return
        val dados = (level.getBlockEntity(ev.pos) as? CropBlockEntity)?.dados ?: return
        val planta = PlantaNbt.ler(dados) ?: return
        if (planta.dono != ev.player.uuid) {
            ev.isCanceled = true
            (ev.player as? ServerPlayer)?.displayClientMessage(Component.literal("Esta planta é de outro jogador."), true)
        }
    }
}
