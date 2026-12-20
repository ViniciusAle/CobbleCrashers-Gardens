package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EventosForcadosTest {
    private val min = 60_000L

    @Test fun forcadoValeAteOFimDaDuracao() {
        val f = EventosForcados(); f.forcar("rain", 10 * min, agora = 1000)
        assertEquals(setOf("rain"), f.ativos(1000 + 10 * min - 1))
        assertEquals(emptySet(), f.ativos(1000 + 10 * min))
    }

    @Test fun semDuracaoValeAteParar() {
        val f = EventosForcados(); f.forcar("heat_wave", null, 0)
        assertEquals(setOf("heat_wave"), f.ativos(Long.MAX_VALUE / 2))
        f.parar("heat_wave"); assertEquals(emptySet(), f.ativos(5))
    }

    @Test fun pararTodosLimpaTudo() {
        val f = EventosForcados(); f.forcar("a", null, 0); f.forcar("b", 5 * min, 0)
        f.pararTodos(); assertEquals(emptySet(), f.ativos(1))
    }

    @Test fun restanteEListaParaOStatus() {
        val f = EventosForcados(); f.forcar("a", 5 * min, 0); f.forcar("b", null, 0)
        assertEquals(mapOf("a" to 3 * min, "b" to null), f.status(2 * min))
        assertTrue(f.status(6 * min).keys == setOf("b"))
    }
}
