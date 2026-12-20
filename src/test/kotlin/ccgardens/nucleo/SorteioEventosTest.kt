package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SorteioEventosTest {
    private val min = 60_000L
    private val defs = listOf(EventoSorteavel("a", 0.5, 10 * min), EventoSorteavel("b", 0.1, 10 * min))

    @Test fun naPrimeiraChamadaSoMarcaOInicio() {
        val s = SorteioEventos(10 * min)
        assertTrue(s.checar(0, defs, emptySet()) { 0.0 }.isEmpty(), "a primeira checagem e depois de um intervalo inteiro")
    }

    @Test fun naoSorteiaAntesDoIntervalo() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertTrue(s.checar(9 * min, defs, emptySet()) { 0.0 }.isEmpty())
    }

    @Test fun sorteiaQuandoOIntervaloPassaESoOsQueAcertam() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        val rolados = s.checar(10 * min, defs, emptySet()) { if (it.id == "a") 0.49 else 0.5 }
        assertEquals(listOf("a"), rolados.map { it.id })
    }

    @Test fun naoSorteiaDeNovoNoMesmoIntervaloNemEventoJaAtivo() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertEquals(listOf("b"), s.checar(10 * min, defs, setOf("a")) { 0.0 }.map { it.id })
        assertTrue(s.checar(10 * min + 1, defs, emptySet()) { 0.0 }.isEmpty())
        assertEquals(2, s.checar(20 * min, defs, emptySet()) { 0.0 }.size)
    }

    @Test fun tempoParadoNaoAcumulaChecagens() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertEquals(2, s.checar(100 * min, defs, emptySet()) { 0.0 }.size, "uma checagem so, sem recuperar as perdidas")
        assertTrue(s.checar(101 * min, defs, emptySet()) { 0.0 }.isEmpty())
    }
}
