package ccgardens.indice

import ccecon.api.Autor
import ccecon.api.Contexto
import ccecon.api.Economia
import ccecon.api.Resultado
import ccecon.api.TipoErro
import ccgardens.nucleo.IndicesJardim
import ccgardens.nucleo.Marco
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor

data class ResultadoResgate(val ok: Boolean, val mensagem: String)

/**
 * Resgate dos marcos do Index: uma vez por marco. Os coins vao pelo Eco com uma chave fixa por jogador e marco: se o servidor
 * cair depois de pagar e antes de gravar o resgate, o jogador clica de novo e o Eco responde CHAVE_REPETIDA (nao paga duas vezes).
 * So depois do pagamento o marco e gravado como resgatado e entao os itens e comandos sao entregues (uma vez). Tudo que mexe
 * em estado ou em inventario roda no [executor] (thread do servidor).
 */
class ServicoIndice(
    private val eco: Economia,
    private val moeda: String,
    private val marcos: () -> List<Marco>,
    private val estado: IndicesJardim,
    private val percentual: (UUID) -> Int,
    private val entregar: (UUID, Marco) -> Unit,
    private val gravou: () -> Unit,
    private val executor: Executor,
    /** Avisa a rede que o marco foi resgatado (o Index vale em todos os realms; a chave do Eco tambem). */
    private val aoResgatar: (UUID, Int) -> Unit = { _, _ -> },
) {
    private val andamento = ConcurrentHashMap.newKeySet<Pair<UUID, Int>>()

    fun chave(j: UUID, marco: Int) = "ccgardens:index:$j:$marco"

    fun resgatar(jogador: UUID, percentualDoMarco: Int): CompletableFuture<ResultadoResgate> {
        val f = CompletableFuture<ResultadoResgate>()
        val marco = marcos().firstOrNull { it.percentual == percentualDoMarco }
        if (marco == null) { f.complete(ResultadoResgate(false, "Esse marco não existe.")); return f }
        if (percentual(jogador) < marco.percentual) { f.complete(ResultadoResgate(false, "Seu Index ainda não chegou a ${marco.percentual}%.")); return f }
        if (marco.percentual in estado.resgatados(jogador)) { f.complete(ResultadoResgate(false, "Você já resgatou o marco de ${marco.percentual}%.")); return f }
        val id = jogador to marco.percentual
        if (!andamento.add(id)) { f.complete(ResultadoResgate(false, "Esse resgate já está em andamento.")); return f }
        fun fim(r: ResultadoResgate) { andamento.remove(id); f.complete(r) }
        try {
            val coins = marco.coins
            if (coins <= 0) { executor.execute { concluir(jogador, marco, ::fim) }; return f }
            eco.depositar(jogador, moeda, coins, Contexto("ccgardens", "index ${marco.percentual}%", chave(jogador, marco.percentual), Autor.MOD)).whenComplete { r, erro ->
                executor.execute {
                    if (erro == null && pago(r)) concluir(jogador, marco, ::fim)
                    else fim(ResultadoResgate(false, "Pagamento recusado (${erro?.message ?: (r as? Resultado.Erro)?.detalhe ?: "erro"}). Nada foi resgatado."))
                }
            }
        } catch (e: Throwable) {
            andamento.remove(id)
            throw e
        }
        return f
    }

    private fun concluir(jogador: UUID, marco: Marco, fim: (ResultadoResgate) -> Unit) {
        if (!estado.marcarResgatado(jogador, marco.percentual)) { fim(ResultadoResgate(false, "Você já resgatou o marco de ${marco.percentual}%.")); return }
        gravou(); aoResgatar(jogador, marco.percentual)
        entregar(jogador, marco)
        fim(ResultadoResgate(true, "Marco de ${marco.percentual}% resgatado!"))
    }

    private fun pago(r: Resultado) = r is Resultado.Ok || (r is Resultado.Erro && r.tipo == TipoErro.CHAVE_REPETIDA)
}
