package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HologramaTest {
    private fun l(estagio: Int = 0, agua: Int = 3, faltaMs: Long? = 90_000, mut: List<String> = emptyList(), mulch: String? = null, exige: Boolean = true) =
        Holograma.linhas("Trigo", "Ana", estagio, agua, exige, faltaMs, mut, mulch)

    @Test fun primeiraLinhaENomeDoCrop() = assertEquals("Trigo", l()[0])

    @Test fun mostraDonoEEstagio() {
        assertTrue(l(estagio = 0).any { it.contains("Broto") })
        assertTrue(l(estagio = 1).any { it.contains("Crescendo") })
        assertTrue(l(estagio = 2, faltaMs = 0).any { it.contains("Madura") })
        assertTrue(l().any { it.contains("Ana") })
    }

    @Test fun tempoRestanteEmMinutosESegundos() {
        assertTrue(l(faltaMs = 90_000).any { it.contains("1 min 30 s") })
        assertTrue(l(faltaMs = 45_000).any { it.contains("45 s") })
    }

    @Test fun semAguaAvisaQueNaoCresce() {
        val x = l(agua = 0, faltaMs = null)
        assertTrue(x.any { it.contains("Sem água") && it.contains("não cresce") })
    }

    @Test fun aguaMostraNivelDeCincoEMaduraNaoMostraAgua() {
        assertTrue(l(agua = 4).any { it.contains("4/5") })
        assertTrue(l(estagio = 2, faltaMs = 0).none { it.contains("Água") })
    }

    @Test fun mostraMutacoesEMulch() {
        val x = l(mut = listOf("Dourado", "Gigantesco"), mulch = "growth")
        assertTrue(x.any { it.contains("Dourado, Gigantesco") })
        assertTrue(x.any { it.contains("growth") })
        assertTrue(l().none { it.contains("Mutações") || it.contains("Mulch") })
    }

    @Test fun cabeNoLimiteDeLinhasECaracteres() {
        val x = l(mut = List(30) { "Mutacao$it" }, mulch = "m".repeat(300))
        assertTrue(x.size <= 12 && x.all { it.length <= 100 })
    }
}
