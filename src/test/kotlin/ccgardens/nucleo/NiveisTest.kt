package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class NiveisTest {
    private val n = Niveis.padrao()

    @Test fun tabelaPadraoTemVinteNiveisEACurvaDeCemVezesNElevadoAUmEMeio() {
        assertEquals(20, n.tabela.size)
        assertEquals(100L, n.tabela[0].xpParaProximo)
        assertEquals(283L, n.tabela[1].xpParaProximo)
        assertEquals(520L, n.tabela[2].xpParaProximo)
        assertNull(n.tabela.last().xpParaProximo, "o ultimo nivel nao tem proximo")
    }

    @Test fun limiteDePlantasDoGdd() {
        assertEquals(60, n.limite(1))
        assertEquals(62, n.limite(2))
        assertEquals(96, n.limite(19))
        assertEquals(100, n.limite(20))
        assertEquals(n.tabela.last().limitePlantas, n.limite(99), "acima do ultimo nivel vale o ultimo")
        assertEquals(60, n.limite(0), "nivel invalido vale o primeiro")
    }

    @Test fun semXpEhNivelUm() {
        val s = n.situacao(0)
        assertEquals(1, s.nivel); assertEquals(0L, s.xpNoNivel); assertEquals(100L, s.xpParaProximo)
    }

    @Test fun noxXpExatoSobeDeNivel() {
        assertEquals(1, n.situacao(99).nivel)
        val s = n.situacao(100)
        assertEquals(2, s.nivel); assertEquals(0L, s.xpNoNivel); assertEquals(283L, s.xpParaProximo)
    }

    @Test fun xpSobrandoFicaNoNivelNovo() {
        val s = n.situacao(100 + 283 + 50)
        assertEquals(3, s.nivel); assertEquals(50L, s.xpNoNivel); assertEquals(520L, s.xpParaProximo)
    }

    @Test fun xpEnormeParaNoUltimoNivel() {
        val s = n.situacao(Long.MAX_VALUE / 2)
        assertEquals(20, s.nivel); assertNull(s.xpParaProximo)
    }

    @Test fun perfisSomamXpEDizemQuantosNiveisSubiu() {
        val p = PerfisJardim()
        val ana = UUID(0, 1)
        val r1 = p.adicionarXp(ana, 150, n)
        assertEquals(1, r1.nivelAntes); assertEquals(2, r1.nivelDepois)
        val r2 = p.adicionarXp(ana, 10, n)
        assertEquals(2, r2.nivelAntes); assertEquals(2, r2.nivelDepois)
        assertEquals(160L, p.xp(ana))
        assertEquals(0L, p.xp(UUID(9, 9)))
    }

    @Test fun xpNegativoOuZeroNaoMudaNada() {
        val p = PerfisJardim(); val ana = UUID(0, 1)
        p.adicionarXp(ana, -50, n); p.adicionarXp(ana, 0, n)
        assertEquals(0L, p.xp(ana))
    }

    @Test fun tabelaPadraoEstaEmOrdemECrescente() {
        assertTrue(n.tabela.zipWithNext().all { (a, b) -> b.nivel == a.nivel + 1 && b.limitePlantas >= a.limitePlantas })
    }
}
