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
import ccgardens.venda.ItemVenda
import ccgardens.venda.PedidoVenda
import ccgardens.venda.ServicoVenda
import net.minecraft.server.level.ServerPlayer
import net.neoforged.neoforge.common.util.FakePlayer

/** A tela do /jardinagem: manda perfil e colheitas, e recebe o pedido de venda. O cliente so diz O QUE quer vender; preco, saldo e itens sao do servidor. */
class TelaJardim(
    private val crops: () -> Map<String, Crop>,
    private val geral: () -> Geral,
    private val gateway: GatewayGardens,
    private val colheita: ColheitaInventario,
    private val venda: ServicoVenda,
    private val saldo: (ServerPlayer, String) -> Long,
    private val simbolo: (String) -> String,
) : GardenScreenGateway {

    fun regras() = RegrasPreco(tetoMultiplicador = geral().tetoMultiplicadorPreco.toDouble())

    /** Preco unitario de hoje (sem mutacoes por enquanto); null se o crop nao existe na config. */
    fun preco(crop: String, estrelas: Int): Long? = crops()[crop]?.let { Preco.calcular(it.precoBase, estrelas, emptyList(), regras()) }

    fun dados(p: ServerPlayer, abrir: Boolean): GardenData {
        val r = gateway.resumo(p.uuid)
        val moeda = geral().moedaVenda
        val linhas = colheita.inventario(p.uuid).entries
            .mapNotNull { (k, qtd) -> preco(k.first, k.second)?.let { GardenLine(k.first, Exemplos.nomeDe(k.first), k.second, qtd.coerceAtMost(Int.MAX_VALUE.toLong()).toInt(), it) } }
            .sortedWith(compareBy({ it.crop }, { -it.stars })).take(ccclient.api.gardens.GardenLimits.MAX_LINES)
        return GardenData(abrir, r.nivel, r.xp, r.xpProximo, r.plantas, r.limite, saldo(p, moeda).coerceAtLeast(0), simbolo(moeda), linhas)
    }

    fun abrir(p: ServerPlayer) { if (p !is FakePlayer) GardenNet.data(p, dados(p, true)) }

    override fun refresh(player: ServerPlayer) { if (player !is FakePlayer) GardenNet.data(player, dados(player, false)) }

    override fun sell(player: ServerPlayer, sale: GardenSale) {
        if (player is FakePlayer) return
        val pedido = PedidoVenda(player.uuid, player.gameProfile.name, sale.requestId, sale.lines.map { ItemVenda(it.crop, it.stars, it.qty, it.price) })
        venda.vender(pedido).whenComplete { r, erro ->
            player.server.execute {
                val msg = if (erro != null) "Erro ao vender; avise um admin." else r.mensagem
                GardenNet.result(player, GardenResult(sale.requestId, erro == null && r.ok, msg.take(200)))
                GardenNet.data(player, dados(player, false))   // precos e inventario novos, inclusive no PRECO_MUDOU
            }
        }
    }
}
