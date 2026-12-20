package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class IndicePlantasTest {
    private val ana = UUID(0, 1)
    private val beto = UUID(0, 2)
    private fun p(n: Long, dim: String = "minecraft:overworld") = PosicaoPlanta(dim, n)

    @Test fun contaPlantasPorDono() {
        val i = IndicePlantas()
        i.adicionar(ana, p(1)); i.adicionar(ana, p(2)); i.adicionar(beto, p(3))
        assertEquals(2, i.contar(ana))
        assertEquals(1, i.contar(beto))
        assertEquals(0, i.contar(UUID(9, 9)))
    }

    @Test fun mesmaPosicaoDuasVezesContaUma() {
        val i = IndicePlantas()
        i.adicionar(ana, p(1)); i.adicionar(ana, p(1))
        assertEquals(1, i.contar(ana))
    }

    @Test fun dimensoesDiferentesSaoPosicoesDiferentes() {
        val i = IndicePlantas()
        i.adicionar(ana, p(1)); i.adicionar(ana, p(1, "minecraft:the_nether"))
        assertEquals(2, i.contar(ana))
    }

    @Test fun removerDevolveODonoEDesconta() {
        val i = IndicePlantas()
        i.adicionar(ana, p(1))
        assertEquals(ana, i.remover(p(1)))
        assertEquals(0, i.contar(ana))
        assertNull(i.remover(p(1)), "remover de novo nao faz nada")
    }

    @Test fun posicaoSoTemUmDono() {
        val i = IndicePlantas()
        i.adicionar(ana, p(1)); i.adicionar(beto, p(1))
        assertEquals(0, i.contar(ana))
        assertEquals(1, i.contar(beto))
        assertEquals(beto, i.donoDe(p(1)))
    }

    @Test fun temVagaRespeitaOLimite() {
        val i = IndicePlantas()
        repeat(5) { i.adicionar(ana, p(it.toLong())) }
        assertFalse(i.temVaga(ana, 5))
        assertTrue(i.temVaga(ana, 6))
        assertTrue(i.temVaga(beto, 5))
    }

    @Test fun viraListaEVoltaSemPerder() {
        val i = IndicePlantas()
        i.adicionar(ana, p(1)); i.adicionar(beto, p(2, "minecraft:the_nether"))
        val volta = IndicePlantas.deEntradas(i.entradas())
        assertEquals(1, volta.contar(ana)); assertEquals(beto, volta.donoDe(p(2, "minecraft:the_nether")))
    }
}
