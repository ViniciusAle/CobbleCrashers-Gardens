package ccgardens.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorFeiraTest {
    private val dez = setOf("wheat", "rye", "carrot", "parsnip", "radish", "beetroot", "potato", "strawberry", "blueberry", "cranberry", "red_flower", "yellow_flower", "blue_flower")

    @Test fun oExemploEmbutidoEValidoComOsDezCrops() {
        val r = LeitorFeira.ler(Exemplos.FEIRA_JSON, "feira.json", dez)
        assertEquals(emptyList(), r.erros)
        assertEquals(13, r.config!!.pool.size); assertEquals(5, r.config!!.vagas); assertEquals(10 * 60_000L, r.config!!.intervaloMs)
        assertTrue(r.config!!.pool.all { it.estoqueMax >= it.estoqueMin && it.cota > 0 && it.preco > 0 })
    }

    @Test fun cropInexistenteEMaxMenorQueMinDaErro() {
        val r = LeitorFeira.ler("""{"pool": {"banana": {"weight": 1, "price": 1, "min_stock": 1, "max_stock": 1, "player_quota": 1}, "wheat": {"weight": 1, "price": 1, "min_stock": 5, "max_stock": 2, "player_quota": 1}}}""", "f.json", dez)
        assertNull(r.config); assertEquals(2, r.erros.size, r.erros.toString())
    }

    @Test fun campoFaltandoOuPoolVazioDaErro() {
        assertTrue(LeitorFeira.ler("""{"pool": {"wheat": {"weight": 1}}}""", "f.json", dez).erros.isNotEmpty())
        assertTrue(LeitorFeira.ler("""{"pool": {}}""", "f.json", dez).erros.any { it.contains("pelo menos uma") })
        assertNull(LeitorFeira.ler("nao e json", "f.json", dez).config)
    }
}
