package ccgardens.nucleo

import java.util.UUID
import kotlin.math.pow

/** Um nivel da tabela: quanto XP leva ao proximo (null no ultimo) e quantas plantas ativas permite. */
data class DefNivel(val nivel: Int, val xpParaProximo: Long?, val limitePlantas: Int)

/** Chances de estrela: `base + porNivel * nivel` (2 estrelas e 3 estrelas, sorteadas juntas num so sorteio). */
data class ChancesEstrela(val base2: Double, val base3: Double, val porNivel2: Double, val porNivel3: Double)

/** Onde o jogador esta na tabela: nivel, XP dentro do nivel e o que falta (null no ultimo nivel). */
data class Situacao(val nivel: Int, val xpNoNivel: Long, val xpParaProximo: Long?)

/** A tabela de niveis (vem do `niveis.json`). Puro. */
data class Niveis(val tabela: List<DefNivel>, val estrelas: ChancesEstrela) {
    fun situacao(xpTotal: Long): Situacao {
        var resto = maxOf(0L, xpTotal)
        for (d in tabela) {
            val prox = d.xpParaProximo
            if (prox == null || resto < prox) return Situacao(d.nivel, resto, prox)
            resto -= prox
        }
        return Situacao(tabela.last().nivel, 0, null)
    }

    /** Plantas ativas permitidas no [nivel]; nivel fora da tabela vale o primeiro ou o ultimo. */
    fun limite(nivel: Int): Int = (tabela.firstOrNull { it.nivel == nivel } ?: if (nivel < 1) tabela.first() else tabela.last()).limitePlantas

    companion object {
        /** 20 niveis, XP para o proximo `100 x n^1,5`, limite de `5 x n` plantas (nivel 1 = 5, nivel 2 = 10, como no GDD). */
        fun padrao(): Niveis = Niveis(
            (1..20).map { DefNivel(it, if (it == 20) null else Math.round(100.0 * it.toDouble().pow(1.5)), if (it == 20) 100 else 58 + 2 * it) },
            ChancesEstrela(base2 = 0.10, base3 = 0.02, porNivel2 = 0.01, porNivel3 = 0.005),
        )
    }
}

/** O XP total de cada jogador (o nivel sempre sai da tabela). */
class PerfisJardim(inicial: Map<UUID, Long> = emptyMap()) {
    private val xps = HashMap<UUID, Long>(inicial)

    /** O que mudou ao ganhar XP. */
    data class Resultado(val nivelAntes: Int, val nivelDepois: Int)

    fun xp(jogador: UUID): Long = xps[jogador] ?: 0L
    fun todos(): Map<UUID, Long> = xps.toMap()
    /** O banco da rede e a verdade: troca o XP deste jogador pelo que ele tem la. */
    fun definir(jogador: UUID, xp: Long) { xps[jogador] = xp }

    fun adicionarXp(jogador: UUID, xp: Long, niveis: Niveis): Resultado {
        val antes = niveis.situacao(xp(jogador)).nivel
        if (xp > 0) xps[jogador] = xp(jogador) + xp
        return Resultado(antes, niveis.situacao(xp(jogador)).nivel)
    }
}

object Estrelas {
    /** Chances de exatamente 2 e de 3 estrelas no [nivel]; a soma nunca passa de 1. */
    fun chances(nivel: Int, c: ChancesEstrela, mult: Double = 1.0): Pair<Double, Double> {
        val c3 = ((c.base3 + c.porNivel3 * nivel) * mult).coerceIn(0.0, 1.0)
        val c2 = ((c.base2 + c.porNivel2 * nivel) * mult).coerceIn(0.0, 1.0 - c3)
        return c2 to c3
    }

    /** 1, 2 ou 3 estrelas com um unico [sorteio] em [0,1): primeiro a faixa de 3, depois a de 2. */
    fun sortear(nivel: Int, c: ChancesEstrela, sorteio: Double, mult: Double = 1.0): Int {
        val (c2, c3) = chances(nivel, c, mult)
        return when {
            sorteio < c3 -> 3
            sorteio < c3 + c2 -> 2
            else -> 1
        }
    }
}
