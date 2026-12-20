package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MulchTest {
    private val seg = 1000L
    private val dono = UUID(1, 2)
    private val base = RegrasCrescimento(crescimentoMs = 600 * seg, exigeAgua = false)
    private fun planta() = Planta("wheat", dono, 0, 0)

    @Test fun velocidadeDoisDobraOCrescimento() {
        val r = base.copy(velocidade = 2.0)
        val p = Avanco.avancar(planta(), 300 * seg, r)
        assertEquals(600 * seg, p.crescimentoMs)
        assertEquals(2, Avanco.estagio(p, r))
    }

    @Test fun velocidadeDoisMetadeDoTempoAteOProximoEstagio() {
        assertEquals(300 * seg, Avanco.proximaTransicaoMs(planta(), base))
        assertEquals(150 * seg, Avanco.proximaTransicaoMs(planta(), base.copy(velocidade = 2.0)))
    }

    @Test fun velocidadeNaoPassaDoTempoDeAgua() {
        val r = base.copy(exigeAgua = true, velocidade = 2.0)
        // agua ate 100 s: so 100 s de relogio contam, a 2x = 200 s de crescimento
        val p = Avanco.avancar(planta().copy(aguaAte = 100 * seg), 600 * seg, r)
        assertEquals(200 * seg, p.crescimentoMs)
    }

    @Test fun bonusDeEstrelasMultiplicaAsChances() {
        val c = ChancesEstrela(base2 = 0.10, base3 = 0.02, porNivel2 = 0.0, porNivel3 = 0.0)
        val (a2, a3) = Estrelas.chances(1, c, 2.0)
        assertEquals(0.20, a2, 1e-9); assertEquals(0.04, a3, 1e-9)
        assertEquals(3, Estrelas.sortear(1, c, 0.03, 2.0))   // 0.03 < 0.04
        assertEquals(2, Estrelas.sortear(1, c, 0.03, 1.0))   // 0.02 <= 0.03 < 0.02 + 0.10
    }

    @Test fun bonusDeEstrelasNuncaPassaDeUmNaSoma() {
        val (c2, c3) = Estrelas.chances(1, ChancesEstrela(0.6, 0.5, 0.0, 0.0), 3.0)
        assertTrue(c2 + c3 <= 1.0 + 1e-9)
    }

    @Test fun ospadroesCobremOsOitoMulchesEMantemOsIds() {
        val m = Mulches.padrao()
        assertEquals(setOf("growth", "humid", "rich", "loamy", "peat", "sandy", "coarse", "surprise"), m.keys)
        assertEquals(2.0, m.getValue("growth").velocidade)
        assertEquals(1.5, m.getValue("humid").aguaMult)
        assertNotNull(m["rich"]); assertTrue(m.getValue("loamy").xpPercent in 1..100)
    }

    @Test fun xpDoMulchSoSobreOXpBaseComTeto() {
        assertEquals(12L, Mulches.xp(10, EfeitoMulch(xpPercent = 20), tetoExtra = 100))
        assertEquals(11L, Mulches.xp(10, EfeitoMulch(xpPercent = 20), tetoExtra = 1))
        assertEquals(10L, Mulches.xp(10, EfeitoMulch(), tetoExtra = 100))
    }

    @Test fun mulchMultiplicaSoAsMutacoesQueDizRespeito() {
        val dourado = DefMutacao("golden", "Dourado", 2.0, VisualMut.DOURADO, 10, FonteMut.TEMPO, 0.1)
        val giga = DefMutacao("giant", "Gigantesco", 3.0, VisualMut.NENHUM, 0, FonteMut.TEMPO, 0.1, gigante = true)
        val chuva = DefMutacao("rainy", "Chuvosa", 1.5, VisualMut.NENHUM, 0, FonteMut.EVENTO, 0.1, evento = "rain")
        val sandy = Mulches.padrao().getValue("sandy"); val coarse = Mulches.padrao().getValue("coarse"); val peat = Mulches.padrao().getValue("peat")
        assertTrue(Mulches.fatorMutacao(sandy, dourado) > 1.0); assertEquals(1.0, Mulches.fatorMutacao(sandy, giga))
        assertTrue(Mulches.fatorMutacao(coarse, giga) > 1.0); assertEquals(1.0, Mulches.fatorMutacao(coarse, dourado))
        assertTrue(Mulches.fatorMutacao(peat, chuva) > 1.0); assertTrue(Mulches.fatorMutacao(peat, dourado) == 1.0)
        assertEquals(1.0, Mulches.fatorMutacao(null, dourado))
    }
}
