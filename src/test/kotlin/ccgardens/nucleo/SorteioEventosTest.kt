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

    @Test fun comUmEventoAtivoNenhumComeca() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertTrue(s.checar(10 * min, defs, setOf("a")) { 0.0 }.isEmpty(), "um evento por vez, sem fila")
        assertTrue(s.checar(10 * min, defs, setOf("fora_da_config")) { 0.0 }.isEmpty(), "evento forcado fora do sorteio tambem conta")
    }

    @Test fun depoisQueOAtualAcabaOProximoSorteioValeNormal() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        s.checar(10 * min, defs, setOf("a")) { 0.0 }
        assertEquals(listOf("a"), s.checar(20 * min, defs, emptySet()) { 0.0 }.map { it.id })
    }

    @Test fun doisQuePassariamNoMesmoInstanteResultamEmUm() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertEquals(1, s.checar(10 * min, defs, emptySet()) { 0.0 }.size)
    }

    @Test fun naoSorteiaDeNovoNoMesmoIntervalo() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertEquals(1, s.checar(10 * min, defs, emptySet()) { 0.0 }.size)
        assertTrue(s.checar(10 * min + 1, defs, emptySet()) { 0.0 }.isEmpty())
    }

    @Test fun tempoParadoNaoAcumulaChecagens() {
        val s = SorteioEventos(10 * min); s.checar(0, defs, emptySet()) { 0.0 }
        assertEquals(1, s.checar(100 * min, defs, emptySet()) { 0.0 }.size, "uma checagem so, sem recuperar as perdidas")
        assertTrue(s.checar(101 * min, defs, emptySet()) { 0.0 }.isEmpty())
    }

    @Test fun forcarSubstituiOEventoAtivo() {
        val f = EventosForcados(); f.forcar("a", 10 * min, 0)
        f.substituir("b", 5 * min, 1 * min)
        assertEquals(setOf("b"), f.ativos(1 * min))
        f.substituir("b", null, 2 * min)
        assertEquals(setOf("b"), f.ativos(100 * min), "sem prazo fica ate parar")
    }
}
