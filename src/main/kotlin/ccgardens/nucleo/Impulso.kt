package ccgardens.nucleo

/**
 * Multiplicador temporario das chances de mutacao, ligado por um admin (para testar e, no futuro, para eventos). Vale ate
 * o fim da duracao (tempo de jardim) ou, sem duracao, ate ser limpo. Fica so na memoria: reiniciar o servidor desliga.
 */
class ImpulsoChance {
    companion object { const val MAXIMO = 1000.0 }

    private var mult = 1.0
    private var ate: Long? = null
    private var ligado = false

    fun definir(multiplicador: Double, duracaoMs: Long?, agora: Long) {
        mult = if (multiplicador > 0) minOf(multiplicador, MAXIMO) else 1.0
        ate = duracaoMs?.let { agora + it }
        ligado = multiplicador > 0
    }

    fun limpar() { ligado = false; ate = null; mult = 1.0 }

    fun ativo(agora: Long): Boolean = ligado && (ate?.let { agora < it } ?: true)

    fun fator(agora: Long): Double = if (ativo(agora)) mult else 1.0

    /** Quanto falta para acabar; null se nao ha impulso ou se nao tem prazo. */
    fun restanteMs(agora: Long): Long? = if (ativo(agora)) ate?.let { it - agora } else null
}
