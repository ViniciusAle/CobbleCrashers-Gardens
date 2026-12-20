package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EstrelasTest {
    private val c = ChancesEstrela(base2 = 0.10, base3 = 0.02, porNivel2 = 0.01, porNivel3 = 0.005)

    @Test fun chancesCrescemComONivelEUmSorteioSoDecide() {
        val (c2, c3) = Estrelas.chances(1, c)
        assertEquals(0.11, c2, 1e-9); assertEquals(0.025, c3, 1e-9)
        val (d2, d3) = Estrelas.chances(11, c)
        assertEquals(0.21, d2, 1e-9); assertEquals(0.075, d3, 1e-9)
    }

    @Test fun sorteioFixoDaAsEstrelasEsperadas() {
        // nivel 1: 3 estrelas se sorteio < 0.025; 2 se < 0.025 + 0.11; senao 1
        assertEquals(3, Estrelas.sortear(1, c, 0.0))
        assertEquals(3, Estrelas.sortear(1, c, 0.0249))
        assertEquals(2, Estrelas.sortear(1, c, 0.025))
        assertEquals(2, Estrelas.sortear(1, c, 0.1349))
        assertEquals(1, Estrelas.sortear(1, c, 0.135))
        assertEquals(1, Estrelas.sortear(1, c, 0.999))
    }

    @Test fun nivelAltoMelhoraAChance() {
        assertEquals(2, Estrelas.sortear(11, c, 0.2))
        assertEquals(1, Estrelas.sortear(1, c, 0.2))
    }

    @Test fun chancesNuncaPassamDeUm() {
        val alto = ChancesEstrela(0.9, 0.9, 0.1, 0.1)
        val (c2, c3) = Estrelas.chances(20, alto)
        assertTrue(c2 + c3 <= 1.0 + 1e-9)
        assertEquals(3, Estrelas.sortear(20, alto, 0.0))
    }
}
