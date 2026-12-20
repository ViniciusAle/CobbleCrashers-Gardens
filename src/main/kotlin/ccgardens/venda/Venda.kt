package ccgardens.venda

import java.util.UUID

/** Uma linha do pedido: [qtd] colheitas de [crop] com [estrelas]; [preco] e o preco unitario que o jogador viu na tela. */
data class ItemVenda(val crop: String, val estrelas: Int, val qtd: Int, val preco: Long, val mut: String = "") {
    fun chave() = ChaveColheita(crop, estrelas, mut)
}

/** O que separa uma pilha de colheita de outra: planta, estrelas e o conjunto de mutacoes ([mut] = ids em ordem, separados por virgula; "" = nenhuma). */
data class ChaveColheita(val crop: String, val estrelas: Int, val mut: String)

data class PedidoVenda(val jogador: UUID, val nome: String, val requestId: Int, val itens: List<ItemVenda>)

data class PrecoItem(val crop: String, val estrelas: Int, val mut: String, val preco: Long)

enum class MotivoVenda { OK, PRECO_MUDOU, SEM_ITEM, PEDIDO_INVALIDO, OCUPADO, DUPLICADO, PAGAMENTO_RECUSADO }

data class ResultadoVenda(
    val ok: Boolean,
    val motivo: MotivoVenda,
    val mensagem: String,
    val total: Long = 0,
    /** So no PRECO_MUDOU: os precos de hoje, para a tela atualizar. */
    val precosNovos: List<PrecoItem> = emptyList(),
)

/** As colheitas no inventario do jogador. Chamado so na thread do servidor; remover e devolver sao tudo-ou-nada. */
interface PortaColheita {
    fun contar(jogador: UUID, chave: ChaveColheita): Long
    fun remover(jogador: UUID, linhas: List<ItemVenda>): Boolean
    /** Devolve; o que nao couber cai aos pes do jogador. False se o jogador nao esta online (nada foi devolvido). */
    fun devolver(jogador: UUID, linhas: List<ItemVenda>): Boolean
}

enum class EstadoVenda(val final: Boolean) {
    RESERVADA(false), REMOVENDO(false), REMOVIDOS(false), PAGA(true),
    DEVOLVENDO(false), DEVOLVIDA(true), RECUSADA(true), PENDENTE_REVISAO(true),
}

/** Snapshot de uma venda; cada linha do diario e um destes. Dinheiro em Long. */
data class TxVenda(
    val id: String,
    val estado: EstadoVenda,
    val ts: Long,
    val jogador: String,
    val nome: String,
    val moeda: String,
    val total: Long,
    val itens: List<ItemVenda>,
    val detalhe: String? = null,
) {
    fun chave() = "ccgardens:venda:$id:pagamento"
}
