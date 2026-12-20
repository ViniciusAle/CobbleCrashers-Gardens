package ccgardens.feira

import java.util.Random
import java.util.UUID

/** Uma semente que a Feira pode oferecer (do `feira.json`). [peso] decide a chance de ser sorteada; o estoque sai entre [estoqueMin] e [estoqueMax]. */
data class ItemFeira(val crop: String, val peso: Int, val preco: Long, val estoqueMin: Int, val estoqueMax: Int, val cota: Int)

data class ConfigFeira(val intervaloMs: Long, val vagas: Int, val pool: List<ItemFeira>)

/** O que esta a venda neste periodo: igual para todos os jogadores. */
data class OfertaFeira(val crop: String, val preco: Long, val estoque: Int, val cota: Int)

object SorteioFeira {
    fun periodo(agora: Long, intervaloMs: Long): Long = Math.floorDiv(agora, maxOf(1L, intervaloMs))

    /** Determinístico: o mesmo periodo e a mesma semente do mundo dao sempre as mesmas ofertas (inclusive depois de reiniciar o servidor). */
    fun ofertas(periodo: Long, semente: Long, cfg: ConfigFeira): List<OfertaFeira> {
        val rnd = Random(semente * 31 + periodo * -7046029254386353131L)
        val restantes = cfg.pool.filter { it.peso > 0 }.toMutableList()
        val out = ArrayList<OfertaFeira>()
        repeat(minOf(cfg.vagas, restantes.size)) {
            val total = restantes.sumOf { it.peso }
            var r = rnd.nextInt(total)
            val i = restantes.indexOfFirst { r -= it.peso; r < 0 }
            val item = restantes.removeAt(i)
            val estoque = item.estoqueMin + if (item.estoqueMax > item.estoqueMin) rnd.nextInt(item.estoqueMax - item.estoqueMin + 1) else 0
            out += OfertaFeira(item.crop, item.preco, estoque, item.cota)
        }
        return out
    }
}

/** REVISAO: cobrado, nao entregue e o estorno falhou; so um admin resolve (nada automatico). */
enum class EstadoPedido { RESERVADO, COBRADO, REVISAO }

/** Uma compra em andamento. Fica no estado gravado ate o item chegar (ou a reserva voltar), para a recuperacao depois de uma queda. */
data class PedidoFeira(val chave: String, val jogador: UUID, val crop: String, val qtd: Int, val total: Long, val periodo: Long, val estado: EstadoPedido)

/** O que a Feira ja vendeu no periodo atual, quanto cada jogador comprou e as compras em andamento. Tudo persistente. */
class EstadoFeira(
    var periodo: Long = Long.MIN_VALUE,
    vendidos: Map<String, Int> = emptyMap(),
    compras: Map<UUID, Map<String, Int>> = emptyMap(),
    pedidos: Collection<PedidoFeira> = emptyList(),
    var seq: Long = 0,
) {
    val vendidos = HashMap<String, Int>(vendidos)
    val compras = HashMap<UUID, MutableMap<String, Int>>().also { m -> compras.forEach { (k, v) -> m[k] = HashMap(v) } }
    val pedidos = LinkedHashMap<String, PedidoFeira>().also { m -> pedidos.forEach { m[it.chave] = it } }

    /** Se o periodo mudou, o estoque e as cotas recomecam. Devolve true se renovou. */
    fun sincronizar(atual: Long): Boolean {
        if (atual == periodo) return false
        periodo = atual; vendidos.clear(); compras.clear(); return true
    }

    fun vendido(crop: String) = vendidos[crop] ?: 0
    fun comprado(j: UUID, crop: String) = compras[j]?.get(crop) ?: 0

    fun reservar(j: UUID, crop: String, qtd: Int) {
        vendidos.merge(crop, qtd, Int::plus)
        compras.getOrPut(j) { HashMap() }.merge(crop, qtd, Int::plus)
    }

    fun devolver(j: UUID, crop: String, qtd: Int) {
        vendidos.merge(crop, -qtd) { a, b -> maxOf(0, a + b) }
        compras[j]?.merge(crop, -qtd) { a, b -> maxOf(0, a + b) }
    }

    fun proximaSeq(): Long = ++seq
}
