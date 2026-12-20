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
        return GardenData(abrir, r.nivel, r.xp, r.xpProximo, r.plantas, r.limite, saldo(p, moeda).coerceAtLeast(0), simbolo(moeda), linhas)
    }

    private fun nomeLinha(k: ChaveColheita): String {
        val defs = mutacoes().associateBy { it.id }
        val nomes = k.mut.split(",").filter { it.isNotEmpty() }.mapNotNull { defs[it]?.nome }
        return Exemplos.nomeDe(k.crop) + if (nomes.isEmpty()) "" else " (" + nomes.joinToString(", ") + ")"
    }

    fun abrir(p: ServerPlayer) { if (p !is FakePlayer) GardenNet.data(p, dados(p, true)) }

    override fun refresh(player: ServerPlayer) { if (player !is FakePlayer) GardenNet.data(player, dados(player, false)) }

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
