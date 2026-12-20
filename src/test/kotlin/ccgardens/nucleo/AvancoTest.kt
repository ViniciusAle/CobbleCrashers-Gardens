package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AvancoTest {
    private val dono = UUID(1, 2)
    private val seg = 1000L
    private val dia = 24 * 3600 * seg

    /** Trigo de 600 s, sem exigir agua (parte 1: ainda nao ha rega). */
    private val semAgua = RegrasCrescimento(crescimentoMs = 600 * seg, exigeAgua = false)
    private val comAgua = semAgua.copy(exigeAgua = true)

    private fun planta(t0: Long = 0, aguaAte: Long = 0) = Planta("wheat", dono, plantadoEm = t0, ultimaAtualizacao = t0, crescimentoMs = 0, aguaAte = aguaAte)

    @Test fun recemPlantadaEstaNoEstagioZero() {
        assertEquals(0, Avanco.estagio(planta(), semAgua))
    }

    @Test fun seiscentosSegundosLevamDoEstagioZeroAoDois() {
        val p = Avanco.avancar(planta(), ate = 600 * seg, regras = semAgua)
        assertEquals(2, Avanco.estagio(p, semAgua))
        assertEquals(600 * seg, p.ultimaAtualizacao)
    }

    @Test fun naMetadeEstaNoEstagioUm() {
        val p = Avanco.avancar(planta(), ate = 300 * seg, regras = semAgua)
        assertEquals(1, Avanco.estagio(p, semAgua))
        assertEquals(0, Avanco.estagio(Avanco.avancar(planta(), 299 * seg, semAgua), semAgua))
    }

    @Test fun naoPassaDoEstagioMaduro() {
        val p = Avanco.avancar(planta(), ate = 5 * dia, regras = semAgua)
        assertEquals(2, Avanco.estagio(p, semAgua))
        assertEquals(600 * seg, p.crescimentoMs)
    }

    @Test fun semAguaNaoCresce() {
        val p = Avanco.avancar(planta(aguaAte = 0), ate = 600 * seg, regras = comAgua)
        assertEquals(0, p.crescimentoMs)
        assertEquals(0, Avanco.estagio(p, comAgua))
        assertEquals(600 * seg, p.ultimaAtualizacao, "o relogio da planta anda mesmo sem crescer")
    }

    @Test fun comAguaSoCrescePeloTempoDaAgua() {
        val p = Avanco.avancar(planta(aguaAte = 200 * seg), ate = 600 * seg, regras = comAgua)
        assertEquals(200 * seg, p.crescimentoMs)
    }

    @Test fun tempoNegativoViraZero() {
        val p = Avanco.avancar(planta(t0 = 1000 * seg), ate = 400 * seg, regras = semAgua)
        assertEquals(0, p.crescimentoMs)
        assertEquals(1000 * seg, p.ultimaAtualizacao, "o relogio nunca anda para tras")
    }

    @Test fun catchUpLimitadoASeteDias() {
        val longa = RegrasCrescimento(crescimentoMs = 30 * dia, exigeAgua = false)
        val p = Avanco.avancar(planta(), ate = 20 * dia, regras = longa)
        assertEquals(7 * dia, p.crescimentoMs)
        assertEquals(20 * dia, p.ultimaAtualizacao)
    }

    @Test fun avancarEmPassosDaOMesmoQueDeUmaVez() {
        val a = Avanco.avancar(Avanco.avancar(planta(), 100 * seg, semAgua), 350 * seg, semAgua)
        val b = Avanco.avancar(planta(), 350 * seg, semAgua)
        assertEquals(b, a)
    }

    @Test fun proximaTransicaoDoBrotoEMetadeDoTempo() {
        val p = Avanco.avancar(planta(), 100 * seg, semAgua)
        assertEquals(200 * seg, Avanco.proximaTransicaoMs(p, semAgua))
    }

    @Test fun proximaTransicaoDoEstagioUmEOFim() {
        val p = Avanco.avancar(planta(), 400 * seg, semAgua)
        assertEquals(200 * seg, Avanco.proximaTransicaoMs(p, semAgua))
    }

    @Test fun maduraNaoTemProximaTransicao() {
        assertNull(Avanco.proximaTransicaoMs(Avanco.avancar(planta(), 700 * seg, semAgua), semAgua))
    }

    @Test fun semAguaAproximaTransicaoEhIndefinida() {
        // sem agua nao ha transicao a agendar: so quando regarem (parte 2)
        assertNull(Avanco.proximaTransicaoMs(planta(aguaAte = 0), comAgua, agora = 0))
    }

    @Test fun proximaTransicaoIncluiACaidaDeNivelDeAgua() {
        // agua ate 1000 s, duracao 1800 s: nivel 3 (restam 1000 s) cai para 2 em 280 s; o estagio 1 so em 300 s
        val p = planta(aguaAte = 1000 * seg)
        assertEquals(280 * seg, Avanco.proximaTransicaoMs(p, comAgua, agora = 0))
    }

    @Test fun maduraComAguaAindaAgendaACaidaDeNivel() {
        // madura aos 600 s; agora=700 s, agua ate 1000 s: restam 300 s (nivel 1), o nivel 0 chega em 300 s
        val p = Avanco.avancar(planta(), 700 * seg, semAgua).copy(aguaAte = 1000 * seg)
        assertEquals(2, Avanco.estagio(p, semAgua))
        assertEquals(300 * seg, Avanco.proximaTransicaoMs(p, semAgua, agora = 700 * seg))
    }
}
