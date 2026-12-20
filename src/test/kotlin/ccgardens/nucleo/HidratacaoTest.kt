package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HidratacaoTest {
    private val seg = 1000L
    private val duracao = 1800 * seg

    @Test fun milEOitocentosSegundosDaoCincoNiveisDeTrezentosESessentaSegundos() {
        assertEquals(360 * seg, Hidratacao.nivelMs(duracao))
    }

    @Test fun recemRegadaTemNivelCinco() {
        assertEquals(5, Hidratacao.nivel(aguaAte = duracao, agora = 0, duracaoMs = duracao))
    }

    @Test fun osNiveisCaemDeTrezentosESessentaEmTrezentosESessentaSegundos() {
        val ate = duracao
        assertEquals(5, Hidratacao.nivel(ate, 359 * seg, duracao))
        assertEquals(4, Hidratacao.nivel(ate, 360 * seg, duracao))
        assertEquals(3, Hidratacao.nivel(ate, 720 * seg, duracao))
        assertEquals(2, Hidratacao.nivel(ate, 1439 * seg, duracao))
        assertEquals(1, Hidratacao.nivel(ate, 1440 * seg, duracao))
        assertEquals(0, Hidratacao.nivel(ate, 1800 * seg, duracao))
        assertEquals(0, Hidratacao.nivel(ate, 9999 * seg, duracao))
    }

    @Test fun semAguaNuncaTemNivel() {
        assertEquals(0, Hidratacao.nivel(aguaAte = 0, agora = 0, duracaoMs = duracao))
    }

    @Test fun regarLevaACinco() {
        val p = Planta("wheat", java.util.UUID(0, 1), 0, 0, aguaAte = 500 * seg)
        val regada = Hidratacao.regar(p, agora = 400 * seg, duracaoMs = duracao)
        assertEquals(400 * seg + duracao, regada.aguaAte)
        assertEquals(5, Hidratacao.nivel(regada.aguaAte, 400 * seg, duracao))
    }

    @Test fun tempoAteACaidaDeNivel() {
        assertEquals(360 * seg, Hidratacao.msAteQueda(duracao, 0, duracao))
        assertEquals(1 * seg, Hidratacao.msAteQueda(duracao, 359 * seg, duracao))
        assertEquals(360 * seg, Hidratacao.msAteQueda(duracao, 360 * seg, duracao))
        assertNull(Hidratacao.msAteQueda(duracao, 1800 * seg, duracao), "seca: nada a agendar")
    }

    @Test fun exibicaoDaAgua() {
        assertEquals(NivelAgua.OK, Hidratacao.exibicao(5)); assertEquals(NivelAgua.OK, Hidratacao.exibicao(3))
        assertEquals(NivelAgua.BAIXA, Hidratacao.exibicao(2)); assertEquals(NivelAgua.BAIXA, Hidratacao.exibicao(1))
        assertEquals(NivelAgua.SECA, Hidratacao.exibicao(0))
    }
}
