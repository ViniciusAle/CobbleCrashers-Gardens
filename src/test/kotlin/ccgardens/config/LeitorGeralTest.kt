package ccgardens.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorGeralTest {
    private val arquivo = "geral.json"

    @Test fun vazioUsaOsPadroes() {
        val r = LeitorGeral.ler("{}", arquivo)
        assertEquals(emptyList(), r.erros)
        val g = r.geral!!
        assertEquals(20, g.regadorCapacidade)
        assertEquals(5, g.ajudaJogadores)
        assertEquals(2, g.ajudaHidratacaoMax)
        assertEquals(3, g.ajudaNivelMinimo)
        assertEquals(50, g.ajudaBonusPercent)
    }

    @Test fun lePersonalizado() {
        val g = LeitorGeral.ler("""{"regador_capacidade": 8, "ajuda_jogadores": 3}""", arquivo).geral!!
        assertEquals(8, g.regadorCapacidade); assertEquals(3, g.ajudaJogadores)
    }

    @Test fun acumulaErros() {
        val r = LeitorGeral.ler("""{"regador_capacidade": 0, "ajuda_jogadores": -1, "ajuda_nivel_minimo": "x"}""", arquivo)
        assertNull(r.geral)
        assertEquals(3, r.erros.size, r.erros.toString())
        assertTrue(r.erros.all { it.startsWith("$arquivo: ") })
    }

    @Test fun regrasDeAjudaSaemDoGeral() {
        val a = LeitorGeral.ler("{}", arquivo).geral!!.regrasAjuda()
        assertEquals(5, a.jogadoresNecessarios); assertEquals(2, a.hidratacaoMaxima); assertEquals(3, a.nivelMinimo)
    }

    @Test fun oExemploEmbutidoEValido() {
        assertEquals(emptyList(), LeitorGeral.ler(Exemplos.GERAL_JSON, arquivo).erros)
    }

    @Test fun moedaETetoDeVendaTemPadraoEPodemMudar() {
        val padrao = LeitorGeral.ler("{}", "geral.json").geral!!
        assertEquals("coins", padrao.moedaVenda); assertEquals(50, padrao.tetoMultiplicadorPreco)
        val g = LeitorGeral.ler("""{"moeda_venda": "gemas", "max_price_multiplier": 10}""", "geral.json").geral!!
        assertEquals("gemas", g.moedaVenda); assertEquals(10, g.tetoMultiplicadorPreco)
        assertEquals(null, LeitorGeral.ler("""{"moeda_venda": 3}""", "geral.json").geral)
    }

    @Test fun regadoresTemPadroesPorTier() {
        val g = LeitorGeral.ler("{}", arquivo).geral!!
        assertEquals(listOf(20, 40, 70, 120), g.regadores.values.map { it.capacidade })
        assertEquals(ccgardens.nucleo.AreaRega.TRES_X_TRES, g.regadores.getValue("diamond").area)
    }

    @Test fun regadoresLeCapacidadeEAreaEMantemOsOutros() {
        val g = LeitorGeral.ler("""{"regadores": {"iron": {"capacity": 50}, "gold": {"area": "2x1"}}}""", arquivo).geral!!
        assertEquals(50, g.regadores.getValue("iron").capacidade); assertEquals(ccgardens.nucleo.AreaRega.DOIS, g.regadores.getValue("iron").area)
        assertEquals(70, g.regadores.getValue("gold").capacidade); assertEquals(ccgardens.nucleo.AreaRega.DOIS, g.regadores.getValue("gold").area)
        assertEquals(20, g.regadores.getValue("brass").capacidade)
    }

    @Test fun regadorCapacidadeAntigaValeParaOLatao() {
        assertEquals(8, LeitorGeral.ler("""{"regador_capacidade": 8}""", arquivo).geral!!.regadores.getValue("brass").capacidade)
    }

    @Test fun regadoresAcumulaErros() {
        val r = LeitorGeral.ler("""{"regadores": {"iron": {"capacity": 0, "area": "5x5"}, "gold": {"capacity": "x"}, "cobre": {}, "diamond": 3}}""", arquivo)
        assertNull(r.geral)
        assertEquals(5, r.erros.size, r.erros.toString())
        assertTrue(r.erros.all { it.startsWith("geral.json: ") })
        assertNull(LeitorGeral.ler("""{"regadores": 3}""", arquivo).geral)
    }
}
