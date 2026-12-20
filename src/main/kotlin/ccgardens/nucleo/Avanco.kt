package ccgardens.nucleo

/**
 * A matematica do crescimento, pura. O estado de uma planta so depende de timestamps, nunca de contagem de ticks:
 * funciona do mesmo jeito com o chunk carregado, descarregado ou o servidor reiniciado no meio.
 */
object Avanco {
    /** Leva a planta de `ultimaAtualizacao` ate [ate]. Tempo negativo (relogio que voltou) nao faz nada; o catch-up tem teto. */
    fun avancar(p: Planta, ate: Long, regras: RegrasCrescimento): Planta {
        val de = p.ultimaAtualizacao
        if (ate <= de) return p
        val decorrido = minOf(ate - de, regras.limiteCatchUpMs)
        val efetivo = if (regras.exigeAgua) (p.aguaAte - de).coerceIn(0, decorrido) else decorrido
        val crescimento = minOf(regras.crescimentoMs, p.crescimentoMs + (efetivo * regras.velocidade).toLong())
        return p.copy(crescimentoMs = crescimento, ultimaAtualizacao = ate)
    }

    /** 0 broto, 1 crescendo (a partir da metade do tempo), 2 maduro (tempo completo). */
    fun estagio(p: Planta, regras: RegrasCrescimento): Int = when {
        p.crescimentoMs >= regras.crescimentoMs -> 2
        p.crescimentoMs * 2 >= regras.crescimentoMs -> 1
        else -> 0
    }

    /**
     * Quanto tempo de jardim falta para o proximo evento que muda o que se ve: o proximo estagio ou a proxima queda de
     * nivel de agua, o que vier primeiro. Null se nao ha o que agendar (madura e seca, ou sem agua e o estagio nao chega).
     */
    fun proximaTransicaoMs(p: Planta, regras: RegrasCrescimento, agora: Long = p.ultimaAtualizacao): Long? {
        val queda = Hidratacao.msAteQueda(p.aguaAte, agora, regras.duracaoAguaMs)
        val estagio = when (estagio(p, regras)) {
            0 -> (regras.crescimentoMs + 1) / 2 - p.crescimentoMs
            1 -> regras.crescimentoMs - p.crescimentoMs
            else -> null
        }?.let { Math.ceil(it / regras.velocidade).toLong() }?.takeUnless { regras.exigeAgua && p.aguaAte - agora < it }
        return listOfNotNull(estagio, queda).minOrNull()
    }
}
