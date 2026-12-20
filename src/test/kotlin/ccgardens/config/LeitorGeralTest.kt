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
}
