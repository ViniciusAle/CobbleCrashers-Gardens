package ccgardens.nucleo

/** O que um mulch muda na planta ate a colheita. 1.0 / 0 = sem efeito. Tudo vem do `mulches.json`. */
data class EfeitoMulch(
    val velocidade: Double = 1.0,
    val aguaMult: Double = 1.0,
    val estrelasMult: Double = 1.0,
    val xpPercent: Int = 0,
    /** Chance das mutacoes de tempo e de evento (nao do Dourado nem do Gigantesco, que tem os seus). */
    val mutacaoMult: Double = 1.0,
    val douradoMult: Double = 1.0,
    val giganteMult: Double = 1.0,
)

object Mulches {
    /** Valores de partida (uma proposta; o dono ajusta no JSON). `surprise` sorteia peat, sandy ou coarse a cada checagem (ver [sorteioSurpresa]). */
    fun padrao(): Map<String, EfeitoMulch> = linkedMapOf(
        "growth" to EfeitoMulch(velocidade = 2.0),
        "humid" to EfeitoMulch(aguaMult = 1.5),
        "rich" to EfeitoMulch(estrelasMult = 1.5),
        "loamy" to EfeitoMulch(xpPercent = 20),
        "peat" to EfeitoMulch(mutacaoMult = 1.5),
        "sandy" to EfeitoMulch(douradoMult = 2.0),
        "coarse" to EfeitoMulch(giganteMult = 2.0),
        "surprise" to EfeitoMulch(),
    )

    /** Os tres mulches que o `surprise` pode imitar a cada checagem. */
    val SURPRESA = listOf("peat", "sandy", "coarse")

    fun sorteioSurpresa(sorteio: Double): String = SURPRESA[(sorteio * SURPRESA.size).toInt().coerceIn(0, SURPRESA.size - 1)]

    /** XP extra do mulch: [xpPercent]% do XP base, limitado a [tetoExtra]. */
    fun xp(base: Long, e: EfeitoMulch, tetoExtra: Long): Long = base + minOf(tetoExtra, base * e.xpPercent / 100)

    /** Fator da chance de [m] dado o mulch [e] (null = sem mulch). */
    fun fatorMutacao(e: EfeitoMulch?, m: DefMutacao): Double {
        if (e == null) return 1.0
        return when {
            m.gigante -> e.giganteMult
            m.visual == VisualMut.DOURADO -> e.douradoMult
            m.fonte == FonteMut.TEMPO || m.fonte == FonteMut.EVENTO -> e.mutacaoMult
            else -> 1.0
        }
    }
}
