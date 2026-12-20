package ccgardens.nucleo

/** Como a planta aparece de longe: a agua so muda o ícone e o solo, nunca o modelo. */
enum class NivelAgua { OK, BAIXA, SECA }

/**
 * Hidratacao de 0 a 5. A duracao da agua se divide em 5 niveis iguais (1800 s dao 360 s por nivel); regar leva a 5.
 * Guardamos so o instante em que a agua acaba (`aguaAte`); o nivel e sempre calculado do relogio.
 */
object Hidratacao {
    const val MAXIMO = 5

    fun nivelMs(duracaoMs: Long): Long = maxOf(1, duracaoMs / MAXIMO)

    fun nivel(aguaAte: Long, agora: Long, duracaoMs: Long): Int {
        val resta = aguaAte - agora
        if (resta <= 0) return 0
        val n = nivelMs(duracaoMs)
        return ((resta + n - 1) / n).toInt().coerceIn(1, MAXIMO)
    }

    /** Rega: leva a 5, ou seja, a agua dura a duracao inteira a partir de [agora]. */
    fun regar(p: Planta, agora: Long, duracaoMs: Long): Planta = p.copy(aguaAte = agora + duracaoMs)

    /** Em quanto tempo o nivel cai, ou null se ja esta seca. */
    fun msAteQueda(aguaAte: Long, agora: Long, duracaoMs: Long): Long? {
        val n = nivel(aguaAte, agora, duracaoMs)
        if (n == 0) return null
        return (aguaAte - agora) - (n - 1) * nivelMs(duracaoMs)
    }

    fun exibicao(nivel: Int): NivelAgua = when {
        nivel >= 3 -> NivelAgua.OK
        nivel >= 1 -> NivelAgua.BAIXA
        else -> NivelAgua.SECA
    }
}
