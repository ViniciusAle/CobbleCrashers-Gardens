package ccgardens.nucleo

/** Multiplicador por estrela (1, 2 e 3 estrelas) e o teto do multiplicador total (0 = sem teto). */
data class RegrasPreco(val multEstrela: List<Double> = listOf(1.0, 1.5, 2.5), val tetoMultiplicador: Double = 50.0)

object Preco {
    /** `base x estrelas x produto das mutacoes`, com teto no multiplicador total, arredondado para baixo, sem passar do Long. */
    fun calcular(base: Long, estrelas: Int, mutacoes: List<Double>, regras: RegrasPreco): Long {
        val porEstrela = regras.multEstrela.getOrElse(estrelas.coerceIn(1, 3) - 1) { 1.0 }
        var mult = porEstrela
        for (m in mutacoes) mult *= m
        if (regras.tetoMultiplicador > 0) mult = minOf(mult, regras.tetoMultiplicador)
        val v = Math.floor(base.toDouble() * mult)
        return if (v >= Long.MAX_VALUE.toDouble()) Long.MAX_VALUE else maxOf(0L, v.toLong())
    }
}
