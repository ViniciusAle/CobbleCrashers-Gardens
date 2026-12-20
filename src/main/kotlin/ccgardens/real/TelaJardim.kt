package ccgardens.real

import ccclient.api.gardens.GardenData
import ccclient.api.gardens.GardenLine
import ccclient.api.gardens.GardenResult
import ccclient.api.gardens.GardenSale
import ccclient.net.GardenNet
import ccclient.net.GardenScreenGateway
import ccgardens.config.Crop
import ccgardens.config.Exemplos
import ccgardens.config.Geral
import ccgardens.nucleo.Preco
import ccgardens.nucleo.RegrasPreco
import ccgardens.venda.ChaveColheita
import ccgardens.venda.ItemVenda
import ccgardens.venda.PedidoVenda
import ccgardens.venda.ServicoVenda
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.common.util.FakePlayer

/** A tela do /jardinagem: manda perfil e colheitas, e recebe o pedido de venda. O cliente so diz O QUE quer vender; preco, saldo e itens sao do servidor. */
class TelaJardim(
    private val crops: () -> Map<String, Crop>,
    private val mutacoes: () -> List<ccgardens.nucleo.DefMutacao>,
    private val geral: () -> Geral,
    private val gateway: GatewayGardens,
    private val colheita: ColheitaInventario,
    private val venda: ServicoVenda,
    private val saldo: (ServerPlayer, String) -> Long,
    private val simbolo: (String) -> String,
    private val indices: ccgardens.nucleo.IndicesJardim,
    private val indexCfg: () -> ccgardens.config.ConfigIndex,
    private val servicoIndice: ccgardens.indice.ServicoIndice,
    private val feira: ccgardens.feira.ServicoFeira,
) : GardenScreenGateway {

    fun regras() = RegrasPreco(tetoMultiplicador = geral().tetoMultiplicadorPreco.toDouble())

    /** Preco unitario de hoje (base x estrelas x mutacoes, com teto); null se o crop nao existe na config. Mutacao que saiu da config nao conta. */
    fun preco(k: ChaveColheita): Long? {
        val defs = mutacoes().associateBy { it.id }
        val mult = k.mut.split(",").filter { it.isNotEmpty() }.mapNotNull { defs[it]?.multiplicador }
        return crops()[k.crop]?.let { Preco.calcular(it.precoBase, k.estrelas, mult, regras()) }
    }

    fun dados(p: ServerPlayer, abrir: Boolean): GardenData {
        val r = gateway.resumo(p.uuid)
        val moeda = geral().moedaVenda
        val linhas = colheita.inventario(p.uuid).entries
            .mapNotNull { (k, qtd) -> preco(k)?.let { GardenLine(k.crop, nomeLinha(k), k.estrelas, qtd.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), it, k.mut) } }
            .sortedWith(compareBy({ it.crop }, { -it.stars }, { it.mut })).take(ccclient.api.gardens.GardenLimits.MAX_LINES)
        return GardenData(abrir, r.nivel, r.xp, r.xpProximo, r.plantas, r.limite, saldo(p, moeda).coerceAtLeast(0), simbolo(moeda), linhas, gateway.buffs(r.nivel))
    }

    private fun nomeLinha(k: ChaveColheita): String {
        val defs = mutacoes().associateBy { it.id }
        val nomes = k.mut.split(",").filter { it.isNotEmpty() }.mapNotNull { defs[it]?.nome }
        return (Exemplos.nomeDe(k.crop) + if (nomes.isEmpty()) "" else " (" + nomes.joinToString(", ") + ")").take(ccclient.api.gardens.GardenLimits.NAME)
    }

    /** Porcentagem do Index do jogador com a config de hoje. */
    fun percentualIndex(j: java.util.UUID): Int = ccgardens.nucleo.Index.percentual(indices.descobertas(j), crops().keys, mutacoes().map { it.id })

    private fun textoRecompensas(m: ccgardens.nucleo.Marco): String = m.recompensas.joinToString(" + ") { r ->
        when (r) {
            is ccgardens.nucleo.Recompensa.Coins -> "${r.valor} ${simbolo(geral().moedaVenda)}"
            is ccgardens.nucleo.Recompensa.Item -> "${r.qtd}x " + (net.minecraft.resources.ResourceLocation.tryParse(r.id)?.let { id -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(id).map { it.description.string }.orElse(r.id) } ?: r.id)
            is ccgardens.nucleo.Recompensa.Comando -> "recompensa especial"
        }
    }.take(ccclient.api.gardens.GardenLimits.MAX_TEXT)

    fun indexDe(p: ServerPlayer): ccclient.api.gardens.GardenIndex {
        val ids = crops().keys.toList().take(ccclient.api.gardens.GardenLimits.INDEX_ROWS)
        val muts = mutacoes().take(ccclient.api.gardens.GardenLimits.INDEX_COLS - 1)
        val desc = indices.descobertas(p.uuid)
        val colunas = listOf(ccgardens.nucleo.Index.NORMAL) + muts.map { it.id }
        val pct = percentualIndex(p.uuid)
        val resg = indices.resgatados(p.uuid)
        return ccclient.api.gardens.GardenIndex(
            pct, listOf("Normal") + muts.map { it.nome.take(ccclient.api.gardens.GardenLimits.NAME) },
            ids.map { c -> ccclient.api.gardens.GardenIndexEntry(c, Exemplos.nomeDe(c), colunas.map { col -> ccgardens.nucleo.Index.chave(c, col) in desc }) },
            indexCfg().marcos.take(ccclient.api.gardens.GardenLimits.MILESTONES).map { m ->
                ccclient.api.gardens.GardenMilestone(m.percentual, ccgardens.nucleo.Index.estado(pct, m, resg).ordinal, textoRecompensas(m))
            },
        )
    }

    fun feiraDe(p: ServerPlayer): ccclient.api.gardens.GardenFair {
        val (_, ofertas) = feira.vitrine()
        return ccclient.api.gardens.GardenFair(feira.restanteMs(), ofertas.take(ccclient.api.gardens.GardenLimits.OFFERS).map { o ->
            ccclient.api.gardens.GardenOffer(o.crop, Exemplos.nomeDe(o.crop), o.preco, feira.disponivel(o), o.cota, o.cota - feira.cotaRestante(p.uuid, o))
        })
    }

    private fun enviar(p: ServerPlayer, abrir: Boolean) { GardenNet.fair(p, feiraDe(p)); GardenNet.index(p, indexDe(p)); GardenNet.data(p, dados(p, abrir)) }

    fun abrir(p: ServerPlayer) { if (p !is FakePlayer) enviar(p, true) }

    override fun refresh(player: ServerPlayer) { if (player !is FakePlayer) enviar(player, false) }

    override fun buy(player: ServerPlayer, buy: ccclient.api.gardens.GardenBuy) {
        if (player is FakePlayer) return
        feira.comprar(player.uuid, buy.crop, buy.qty).whenComplete { r, erro ->
            player.server.execute {
                GardenNet.result(player, GardenResult(buy.requestId, erro == null && r.ok, (if (erro != null) "Erro na compra; avise um admin." else r.mensagem).take(200)))
                enviar(player, false)
            }
        }
    }

    override fun claim(player: ServerPlayer, claim: ccclient.api.gardens.GardenClaim) {
        if (player is FakePlayer) return
        servicoIndice.resgatar(player.uuid, claim.percent).whenComplete { r, erro ->
            player.server.execute {
                GardenNet.result(player, GardenResult(claim.requestId, erro == null && r.ok, (if (erro != null) "Erro ao resgatar; avise um admin." else r.mensagem).take(200)))
                enviar(player, false)
            }
        }
    }

    override fun inspect(player: ServerPlayer, pos: net.minecraft.core.BlockPos) {
        if (player is FakePlayer) return
        gateway.descrever(player, pos)?.let { GardenNet.info(player, ccclient.api.gardens.GardenInfo(pos.x, pos.y, pos.z, it)) }
    }

    override fun sell(player: ServerPlayer, sale: GardenSale) {
        if (player is FakePlayer) return
        val pedido = PedidoVenda(player.uuid, player.gameProfile.name, sale.requestId, sale.lines.map { ItemVenda(it.crop, it.stars, it.qty, it.price, it.mut) })
        venda.vender(pedido).whenComplete { r, erro ->
            player.server.execute {
                val msg = if (erro != null) "Erro ao vender; avise um admin." else r.mensagem
                GardenNet.result(player, GardenResult(sale.requestId, erro == null && r.ok, msg.take(200)))
                GardenNet.data(player, dados(player, false))   // precos e inventario novos, inclusive no PRECO_MUDOU
            }
        }
    }
}
