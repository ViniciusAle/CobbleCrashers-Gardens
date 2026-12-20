package ccgardens.nucleo

data class EventoSorteavel(val id: String, val chance: Double, val duracaoMs: Long)

/**
 * O sorteio dos eventos naturais: a cada [checagemMs] de tempo de jardim cada evento parado tem a sua chance de comecar
 * (e dura o que a config disser). Tempo perdido (servidor desligado, lag) nao gera checagens extras: so uma.
 */
class SorteioEventos(private val checagemMs: Long) {
    private var proxima: Long? = null

    /** Os eventos que comecam agora. [sorteio] devolve um numero em [0, 1) por evento; comeca se for menor que a chance. */
    fun checar(agora: Long, defs: List<EventoSorteavel>, ativos: Set<String>, sorteio: (EventoSorteavel) -> Double): List<EventoSorteavel> {
        val p = proxima
        if (p == null) { proxima = agora + checagemMs; return emptyList() }
        if (agora < p) return emptyList()
        proxima = agora + checagemMs
        return defs.filter { it.id !in ativos && sorteio(it) < it.chance }
    }
}
