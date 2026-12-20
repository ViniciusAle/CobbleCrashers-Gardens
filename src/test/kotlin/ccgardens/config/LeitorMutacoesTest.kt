package ccgardens.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorMutacoesTest {
    @Test fun osExemplosEmbutidosSaoValidosEConsistentes() {
        val ev = LeitorEventos.ler(Exemplos.EVENTOS_JSON, "eventos.json")
        assertEquals(emptyList(), ev.erros)
        val mu = LeitorMutacoes.ler(Exemplos.MUTACOES_JSON, "mutacoes.json", ev.config!!.eventos.map { it.id }.toSet())
        assertEquals(emptyList(), mu.erros)
        assertTrue(mu.mutacoes.any { it.gigante } && mu.mutacoes.any { it.visual == ccgardens.nucleo.VisualMut.DOURADO })
        assertEquals(setOf("rain", "full_moon", "heat_wave", "wind", "spring_wind", "autumn_wind", "summer_wind", "winter_wind", "star_shower"), ev.config!!.eventos.map { it.id }.toSet())
        assertTrue(mu.mutacoes.count { it.fonte == ccgardens.nucleo.FonteMut.EVENTO } == 9, "uma mutacao por evento")
    }

    @Test fun osExemplosDosEventosTemChanceEDuracaoDe10Minutos() {
        val c = LeitorEventos.ler(Exemplos.EVENTOS_JSON, "eventos.json").config!!
        assertEquals(10 * 60_000L, c.checagemMs)
        assertTrue(c.eventos.all { it.duracaoMs == 10 * 60_000L && it.chance > 0 })
    }

    @Test fun mutacaoDeProximidadeLeOPadraoOsVizinhosEONivel() {
        val r = LeitorMutacoes.ler(Exemplos.MUTACOES_JSON, "m.json", setOf("rain", "full_moon", "heat_wave", "wind", "spring_wind", "autumn_wind", "summer_wind", "winter_wind", "star_shower"))
        assertEquals(emptyList(), r.erros)
        val c = r.mutacoes.first { it.id == "crowned" }
        assertEquals(ccgardens.nucleo.PadraoProx.COROA, c.padrao); assertEquals(4, c.vizinhos); assertEquals(3, c.nivelMin)
        assertEquals(ccgardens.nucleo.PadraoProx.INTERCALADO, r.mutacoes.first { it.id == "strange" }.padrao)
        assertEquals(ccgardens.nucleo.VisualMut.ESTRANHO, r.mutacoes.first { it.id == "strange" }.visual)
    }

    @Test fun proximidadeSemPadraoOuCoroaComNumeroRuimDaErro() {
        val a = LeitorMutacoes.ler("""{"mutations": {"a": {"price_multiplier": 1, "source": "proximity", "chance": 0.1}}}""", "m.json", emptySet())
        assertTrue(a.erros.any { it.contains("pattern") }, a.erros.toString())
        val b = LeitorMutacoes.ler("""{"mutations": {"a": {"price_multiplier": 1, "source": "proximity", "pattern": "crown", "neighbors": 3, "chance": 0.1}}}""", "m.json", emptySet())
        assertTrue(b.erros.any { it.contains("2, 4 ou 6") }, b.erros.toString())
    }

    @Test fun eventoComTipoOuChanceInvalidosDaErro() {
        val r = LeitorEventos.ler("""{"tick_interval_seconds": 0, "events": {"x": {"type": "tornado"}, "y": {"type": "heat_wave", "chance": 2}}}""", "e.json")
        assertNull(r.config)
        assertTrue(r.erros.size == 3, r.erros.toString())
    }

    @Test fun mutacaoComEventoInexistenteOuCampoRuimDaErro() {
        val r = LeitorMutacoes.ler("""{"mutations": {"a": {"price_multiplier": 0, "source": "event", "event": "nada", "chance": 5, "visual": "azul"}}}""", "m.json", setOf("rain"))
        assertTrue(r.mutacoes.isEmpty())
        assertTrue(r.erros.size >= 4, r.erros.toString())
    }

    @Test fun mutacaoDeEventoPrecisaDoCampoEvent() {
        val r = LeitorMutacoes.ler("""{"mutations": {"a": {"price_multiplier": 1.5, "source": "event", "chance": 0.1}}}""", "m.json", setOf("rain"))
        assertTrue(r.erros.any { "event" in it })
    }
}
