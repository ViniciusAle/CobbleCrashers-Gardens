package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class VizinhancaTest {
    private fun def(p: PadraoProx, n: Int, nivel: Int = 0) =
        DefMutacao("x", "X", 1.5, VisualMut.NENHUM, 0, FonteMut.PROXIMIDADE, 1.0, padrao = p, vizinhos = n, nivelMin = nivel)

    private fun viz(vararg v: Vizinho?): List<Vizinho?> = (v.toList() + List(8) { null }).take(8)
    private val trigo = Vizinho("wheat", true)
    private val trigoVerde = Vizinho("wheat", false)
    private val beterraba = Vizinho("beetroot", true)

    @Test fun grupoContaSoMesmaCropProntaEMaduraERegada() {
        val d = def(PadraoProx.GRUPO, 2)
        assertTrue(Vizinhanca.atende(d, "wheat", viz(trigo, trigo), 1))
        assertFalse(Vizinhanca.atende(d, "wheat", viz(trigo, trigoVerde, beterraba, null), 1), "verde e outra crop nao contam")
        assertFalse(Vizinhanca.atende(d, "wheat", viz(trigo), 1))
    }

    @Test fun intercaladoContaSoCropDiferentePronta() {
        val d = def(PadraoProx.INTERCALADO, 1)
        assertTrue(Vizinhanca.atende(d, "wheat", viz(beterraba), 1))
        assertFalse(Vizinhanca.atende(d, "wheat", viz(trigo, trigo), 1))
        assertFalse(Vizinhanca.atende(d, "wheat", viz(Vizinho("beetroot", false)), 1), "diferente mas nao pronta")
    }

    @Test fun coroaExigeNivelMinimoEAContagem() {
        val d = def(PadraoProx.COROA, 4, nivel = 5)
        val quatro = viz(trigo, trigo, trigo, trigo)
        assertTrue(Vizinhanca.atende(d, "wheat", quatro, 5))
        assertFalse(Vizinhanca.atende(d, "wheat", quatro, 4), "nivel baixo")
        assertFalse(Vizinhanca.atende(d, "wheat", viz(trigo, trigo, trigo), 9), "so 3 vizinhos")
    }

    @Test fun mutacaoSemPadraoNuncaAtende() = assertFalse(Vizinhanca.atende(DefMutacao("x", "X", 1.0, VisualMut.NENHUM, 0, FonteMut.PROXIMIDADE, 1.0), "wheat", viz(trigo), 1))

    @Test fun grade3x3TemOitoVizinhosSemOCentro() {
        val d = Vizinhanca.DESLOCAMENTOS
        assertEquals(8, d.size); assertEquals(8, d.toSet().size); assertFalse(0 to 0 in d)
        assertTrue(d.all { (x, z) -> x in -1..1 && z in -1..1 })
    }
}
