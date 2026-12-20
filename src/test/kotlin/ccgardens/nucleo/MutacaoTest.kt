package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MutacaoTest {
    private val dono = UUID(0, 1)
    private val s = 1000L
    private val chuva = DefMutacao("chuvosa", "Chuvosa", 1.5, VisualMut.NENHUM, 0, FonteMut.EVENTO, 0.1, evento = "rain")
    private val dourado = DefMutacao("dourado", "Dourado", 2.0, VisualMut.DOURADO, 10, FonteMut.TEMPO, 0.01)
    private val gigante = DefMutacao("gigantesco", "Gigantesco", 3.0, VisualMut.NENHUM, 0, FonteMut.TEMPO, 0.02, gigante = true)
    private val regras = RegrasMutacao(60 * s, 100, listOf(chuva, dourado, gigante))
    private fun planta(rolagem: Long = 0, aguaAte: Long = 10_000_000, mut: Set<String> = emptySet()) =
        Planta("wheat", dono, 0, rolagem, aguaAte = aguaAte, mutacoes = mut, ultimaRolagem = rolagem)
    private val nada: (DefMutacao) -> Double = { 1.0 }
    /** Sorteio que sempre acerta (0,0) ou sempre erra (0,99). */
    private val acerta = { 0.0 }
    private val erra = { 0.99 }

    // ---- historico de eventos
    @Test fun historicoMedeASobreposicaoDeJanelas() {
        val h = HistoricoEventos()
        h.abrir("rain", 100 * s); h.fechar("rain", 400 * s)
        assertEquals(300 * s, h.sobreposicaoMs("rain", 0, 1000 * s))
        assertEquals(100 * s, h.sobreposicaoMs("rain", 300 * s, 1000 * s))
        assertEquals(0L, h.sobreposicaoMs("rain", 500 * s, 1000 * s))
        assertEquals(0L, h.sobreposicaoMs("outro", 0, 1000 * s))
    }

    @Test fun janelaAbertaContaAteOLimite() {
        val h = HistoricoEventos(); h.abrir("rain", 100 * s)
        assertEquals(50 * s, h.sobreposicaoMs("rain", 0, 150 * s))
        assertTrue(h.ativo("rain")); h.fechar("rain", 200 * s); assertFalse(h.ativo("rain"))
    }

    @Test fun atualizarAbreEFechaPelaListaDeAtivos() {
        val h = HistoricoEventos()
        h.atualizar(100 * s, setOf("rain"))
        h.atualizar(200 * s, setOf("rain"))
        h.atualizar(300 * s, emptySet())
        assertEquals(200 * s, h.sobreposicaoMs("rain", 0, 1000 * s))
        assertEquals(1, h.janelas("rain").size)
    }

    @Test fun podarTiraJanelasAntigas() {
        val h = HistoricoEventos(); h.abrir("rain", 0); h.fechar("rain", 100 * s); h.abrir("rain", 500 * s); h.fechar("rain", 600 * s)
        h.podar(300 * s)
        assertEquals(listOf(500 * s to 600 * s), h.janelas("rain"))
    }

    // ---- rolagens
    @Test fun semTempoDecorridoNaoRola() {
        val r = Mutacoes.rolar(planta(rolagem = 1000 * s), 1030 * s, regras, HistoricoEventos(), nada, sorteio = acerta)
        assertEquals(emptySet(), r.novas); assertEquals(1000 * s, r.ultimaRolagem)
    }

    @Test fun mutacaoDeTempoRolaUmaVezPorIntervalo() {
        val r = Mutacoes.rolar(planta(), 60 * s, regras, HistoricoEventos(), nada, sorteio = acerta)
        assertEquals(setOf("dourado", "gigantesco"), r.novas)
        assertEquals(60 * s, r.ultimaRolagem)
    }

    @Test fun errandoOSorteioNaoGanhaNada() {
        assertEquals(emptySet(), Mutacoes.rolar(planta(), 600 * s, regras, HistoricoEventos(), nada, sorteio = erra).novas)
    }

    @Test fun mutacaoDeEventoSoRolaComEventoAtivoNaJanela() {
        val h = HistoricoEventos()
        assertFalse("chuvosa" in Mutacoes.rolar(planta(), 600 * s, regras, h, nada, sorteio = acerta).novas)
        h.abrir("rain", 0); h.fechar("rain", 600 * s)
        assertTrue("chuvosa" in Mutacoes.rolar(planta(), 600 * s, regras, h, nada, sorteio = acerta).novas)
    }

    @Test fun eventoCurtoDemaisNaoCompletaUmIntervalo() {
        val h = HistoricoEventos(); h.abrir("rain", 0); h.fechar("rain", 30 * s)
        assertFalse("chuvosa" in Mutacoes.rolar(planta(), 600 * s, regras, h, nada, sorteio = acerta).novas)
    }

    @Test fun soContaOTempoComAgua() {
        // a agua acabou em 30 s: nao completa um intervalo de 60 s
        val r = Mutacoes.rolar(planta(aguaAte = 30 * s), 600 * s, regras, HistoricoEventos(), nada, sorteio = acerta)
        assertEquals(emptySet(), r.novas)
    }

    @Test fun naoRepeteMutacaoQueAPlantaJaTem() {
        val r = Mutacoes.rolar(planta(mut = setOf("dourado")), 60 * s, regras, HistoricoEventos(), nada, sorteio = acerta)
        assertEquals(setOf("gigantesco"), r.novas)
    }

    @Test fun catchUpTemTetoDeRolagens() {
        // 100 rolagens no maximo: com chance 1% de acerto por rolagem e sorteio fixo, so importa que nao estoure
        var chamadas = 0
        Mutacoes.rolar(planta(aguaAte = 1_000_000_000), 10_000_000 * s, RegrasMutacao(60 * s, 5, listOf(DefMutacao("x", "X", 1.0, VisualMut.NENHUM, 0, FonteMut.TEMPO, 0.5))), HistoricoEventos(), nada) { chamadas++; 0.99 }
        assertEquals(5, chamadas)
    }

    @Test fun bonusMultiplicaAChanceDaMutacao() {
        // sorteio 0,015: nao passa de 1% (dourado), passa de 1% x 2
        val sorteio = { 0.015 }
        assertEquals(emptySet(), Mutacoes.rolar(planta(), 60 * s, RegrasMutacao(60 * s, 100, listOf(dourado)), HistoricoEventos(), nada, sorteio = sorteio).novas)
        assertEquals(setOf("dourado"), Mutacoes.rolar(planta(), 60 * s, RegrasMutacao(60 * s, 100, listOf(dourado)), HistoricoEventos(), { 2.0 }, sorteio = sorteio).novas)
    }

    @Test fun chanceNuncaPassaDeUm() {
        assertEquals(setOf("dourado"), Mutacoes.rolar(planta(), 60 * s, RegrasMutacao(60 * s, 100, listOf(dourado)), HistoricoEventos(), { 1000.0 }, sorteio = { 0.9999 }).novas)
    }

    // ---- efeito das mutacoes
    @Test fun visualVenceAMaiorPrioridadeEGiganteCombina() {
        val todas = mapOf("dourado" to dourado, "gigantesco" to gigante, "chuvosa" to chuva, "estranha" to DefMutacao("estranha", "Estranha", 1.2, VisualMut.ESTRANHO, 5, FonteMut.PROXIMIDADE, 0.1))
        val a = Mutacoes.aparencia(setOf("dourado", "estranha", "gigantesco"), todas)
        assertEquals(VisualMut.DOURADO, a.visual); assertTrue(a.gigante)
        assertEquals(VisualMut.NENHUM, Mutacoes.aparencia(setOf("chuvosa"), todas).visual)
        assertFalse(Mutacoes.aparencia(emptySet(), todas).gigante)
    }

    @Test fun multiplicadoresIgnoramIdDesconhecido() {
        val todas = mapOf("dourado" to dourado, "chuvosa" to chuva)
        assertEquals(listOf(1.5, 2.0), Mutacoes.multiplicadores(setOf("chuvosa", "dourado", "sumiu"), todas).sorted())
    }
}

class MutacaoProximidadeTest {
    private val min = 60_000L
    private val prox = DefMutacao("strange", "Estranha", 2.0, VisualMut.ESTRANHO, 5, FonteMut.PROXIMIDADE, 1.0, padrao = PadraoProx.INTERCALADO)
    private val regras = RegrasMutacao(min, 100, listOf(prox))
    private fun planta() = Planta("wheat", java.util.UUID.randomUUID(), plantadoEm = 0, ultimaAtualizacao = 0, aguaAte = 100 * min, ultimaRolagem = 0)

    @Test fun rolaSoQuandoACondicaoDaVizinhancaVale() {
        val com = Mutacoes.rolar(planta(), 3 * min, regras, HistoricoEventos(), { 1.0 }, condicao = { true }) { 0.0 }
        assertEquals(setOf("strange"), com.novas)
        val sem = Mutacoes.rolar(planta(), 3 * min, regras, HistoricoEventos(), { 1.0 }, condicao = { false }) { 0.0 }
        assertTrue(sem.novas.isEmpty())
    }

    @Test fun semCondicaoPassadaOPadraoNaoMudaOsOutrosTipos() {
        val tempo = DefMutacao("t", "T", 1.0, VisualMut.NENHUM, 0, FonteMut.TEMPO, 1.0)
        val r = Mutacoes.rolar(planta(), 2 * min, RegrasMutacao(min, 100, listOf(tempo)), HistoricoEventos(), { 1.0 }, sorteio = { 0.0 })
        assertEquals(setOf("t"), r.novas)
    }
}
