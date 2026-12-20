package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AjudaTest {
    private val dono = UUID(0, 1)
    private val regras = RegrasAjuda(jogadoresNecessarios = 5, hidratacaoMaxima = 2, nivelMinimo = 3)
    private fun amigo(n: Long) = UUID(1, n)

    private fun ajudar(e: EstadoAjuda, quem: UUID, hidratacao: Int = 1, nivel: Int = 3) = Ajuda.registrar(e, dono, quem, hidratacao, nivel, regras)

    @Test fun cincoJogadoresDiferentesDaoOBonus() {
        var e = EstadoAjuda()
        for (n in 1L..4L) e = ajudar(e, amigo(n))
        assertFalse(e.bonus)
        e = ajudar(e, amigo(5))
        assertTrue(e.bonus)
        assertEquals(5, e.ajudantes.size)
    }

    @Test fun oDonoNaoConta() {
        val e = ajudar(EstadoAjuda(), dono)
        assertEquals(0, e.ajudantes.size)
    }

    @Test fun cadaJogadorContaUmaVez() {
        var e = EstadoAjuda()
        repeat(10) { e = ajudar(e, amigo(1)) }
        assertEquals(1, e.ajudantes.size)
        assertFalse(e.bonus)
    }

    @Test fun soContaComHidratacaoDoisOuMenos() {
        assertEquals(0, ajudar(EstadoAjuda(), amigo(1), hidratacao = 3).ajudantes.size)
        assertEquals(1, ajudar(EstadoAjuda(), amigo(1), hidratacao = 2).ajudantes.size)
        assertEquals(1, ajudar(EstadoAjuda(), amigo(2), hidratacao = 0).ajudantes.size)
    }

    @Test fun precisaDoNivelMinimo() {
        assertEquals(0, ajudar(EstadoAjuda(), amigo(1), nivel = 2).ajudantes.size)
        assertEquals(1, ajudar(EstadoAjuda(), amigo(1), nivel = 3).ajudantes.size)
    }

    @Test fun obonusFicaAteAColheitaEUmaSoVez() {
        var e = EstadoAjuda()
        for (n in 1L..5L) e = ajudar(e, amigo(n))
        val depois = ajudar(e, amigo(6))
        assertTrue(depois.bonus)
        assertEquals(e.ajudantes, depois.ajudantes, "depois do bonus ninguem mais e registrado")
    }
}
