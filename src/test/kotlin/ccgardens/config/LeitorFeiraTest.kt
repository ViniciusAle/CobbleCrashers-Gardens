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

    @Test fun sementesPadraoDeVegetalCustamCercaDeUmQuintoDaVenda() {
        val precos = com.google.gson.JsonParser.parseString(Exemplos.FEIRA_JSON).asJsonObject.getAsJsonObject("pool")
            .entrySet().associate { it.key to it.value.asJsonObject.get("price").asInt }
        assertEquals(mapOf("wheat" to 5, "rye" to 8, "carrot" to 12, "parsnip" to 18, "radish" to 22, "beetroot" to 30,
            "potato" to 40, "strawberry" to 60, "blueberry" to 95, "cranberry" to 140,
            "red_flower" to 25, "yellow_flower" to 25, "blue_flower" to 25), precos)
    }

    @Test fun sementeDeVegetalCustaNoMaximoUmQuartoDaVenda() {
        val pool = com.google.gson.JsonParser.parseString(Exemplos.FEIRA_JSON).asJsonObject.getAsJsonObject("pool")
        for (p in Exemplos.PADROES.filter { pool.has(it.id) && !it.id.endsWith("_flower") }) {
            val semente = pool.getAsJsonObject(p.id).get("price").asLong
            assertTrue(semente <= p.precoBase * 25 / 100, "${p.id}: semente $semente, venda a 25% ${p.precoBase * 25 / 100}")
        }
    }

    @Test fun floresBasicasTemEstoqueParaEncherOCanteiro() {
        val flor = com.google.gson.JsonParser.parseString(Exemplos.FEIRA_JSON).asJsonObject.getAsJsonObject("pool").getAsJsonObject("red_flower")
        assertEquals(listOf(20, 30, 20), listOf("min_stock", "max_stock", "player_quota").map { flor.get(it).asInt })
    }
}
