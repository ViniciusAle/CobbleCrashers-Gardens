package ccgardens.nucleo

/** Eventos ligados a mao por um admin (para testar e para eventos futuros): valem alem do que o clima e o calendario decidem. So memoria. */
class EventosForcados {
    private val ate = HashMap<String, Long?>()   // null = ate parar

    fun forcar(id: String, duracaoMs: Long?, agora: Long) { ate[id] = duracaoMs?.let { agora + it } }
    /** Evento ligado por admin: troca o que estiver ativo (um evento por vez; a vontade do admin ganha). */
    fun substituir(id: String, duracaoMs: Long?, agora: Long) { ate.clear(); forcar(id, duracaoMs, agora) }
    fun parar(id: String) { ate.remove(id) }
    fun pararTodos() = ate.clear()

    fun ativos(agora: Long): Set<String> = ate.filter { (_, t) -> t == null || agora < t }.keys.toSet()

    /** id -> ms restantes (null = sem prazo), so dos ativos. */
    fun status(agora: Long): Map<String, Long?> = ate.filter { (_, t) -> t == null || agora < t }.mapValues { (_, t) -> t?.let { it - agora } }
}
