package ccgardens.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorCropTest {
    private val arquivo = "crops/wheat.json"

    @Test fun leUmTrigoValido() {
        val r = LeitorCrop.ler("wheat", """{"growth_time_seconds": 600, "water_duration_seconds": 1800, "precisa_agua": true, "precisa_espaco_acima": true}""", arquivo)
        assertEquals(emptyList(), r.erros)
        val c = assertNotNull(r.crop)
        assertEquals("wheat", c.id)
        assertEquals(600_000L, c.crescimentoMs)
        assertEquals(1_800_000L, c.duracaoAguaMs)
        assertTrue(c.precisaAgua && c.precisaEspacoAcima)
    }

    @Test fun opcionaisTemPadrao() {
        val c = assertNotNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 60, "precisa_espaco_acima": false}""", arquivo).crop)
        assertEquals(false, c.precisaAgua)
        assertEquals(1_800_000L, c.duracaoAguaMs)
    }

    @Test fun acumulaTodosOsErros() {
        val r = LeitorCrop.ler("wheat", """{"water_duration_seconds": -5, "precisa_agua": "sim"}""", arquivo)
        assertNull(r.crop)
        assertEquals(4, r.erros.size, r.erros.toString())
        assertTrue(r.erros.all { it.startsWith("$arquivo: ") }, "cada erro diz o arquivo")
        assertTrue(r.erros.any { "growth_time_seconds" in it && "ausente" in it })
        assertTrue(r.erros.any { "precisa_espaco_acima" in it && "ausente" in it })
        assertTrue(r.erros.any { "water_duration_seconds" in it })
        assertTrue(r.erros.any { "precisa_agua" in it })
    }

    @Test fun numeroNegativoOuZeroNaoVale() {
        for (v in listOf("0", "-1")) {
            val r = LeitorCrop.ler("wheat", """{"growth_time_seconds": $v, "precisa_espaco_acima": true}""", arquivo)
            assertNull(r.crop)
            assertTrue(r.erros.single().contains("growth_time_seconds"))
        }
    }

    @Test fun jsonQuebradoViraUmErro() {
        val r = LeitorCrop.ler("wheat", "{ nao e json", arquivo)
        assertNull(r.crop)
        assertEquals(1, r.erros.size)
    }

    @Test fun raizQueNaoEObjetoViraUmErro() {
        val r = LeitorCrop.ler("wheat", "[1,2]", arquivo)
        assertNull(r.crop)
        assertEquals(1, r.erros.size)
    }

    @Test fun regrasDeCrescimentoSaemDoCrop() {
        val c = assertNotNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 600, "precisa_agua": true, "precisa_espaco_acima": true}""", arquivo).crop)
        val regras = c.regras()
        assertEquals(600_000L, regras.crescimentoMs)
        assertTrue(regras.exigeAgua)
    }

    @Test fun oExemploEmbutidoEValido() {
        val r = LeitorCrop.ler("wheat", Exemplos.WHEAT_JSON, arquivo)
        assertEquals(emptyList(), r.erros)
        assertEquals(600_000L, r.crop!!.crescimentoMs)
        assertTrue(r.crop!!.precisaAgua, "o trigo precisa de agua (parte 2)")
        assertTrue(r.crop!!.precisaEspacoAcima, "trigo e alto")
    }

    @Test fun xpDaColheitaTemPadraoEValida() {
        assertEquals(10L, assertNotNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 60, "precisa_espaco_acima": false}""", arquivo).crop).xpColheita)
        assertEquals(25L, assertNotNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 60, "precisa_espaco_acima": false, "xp_colheita": 25}""", arquivo).crop).xpColheita)
        assertNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 60, "precisa_espaco_acima": false, "xp_colheita": 0}""", arquivo).crop)
    }

    @Test fun todosOsExemplosDeCropSaoValidos() {
        for (p in Exemplos.PADROES) {
            val r = LeitorCrop.ler(p.id, Exemplos.cropJson(p), "crops/${p.id}.json")
            assertEquals(emptyList(), r.erros, p.id)
            assertEquals(p.precoBase, r.crop!!.precoBase, p.id)
            assertEquals(p.alto, r.crop!!.precisaEspacoAcima, p.id)
        }
    }

    @Test fun precoBaseTemPadraoEValida() {
        assertEquals(10L, assertNotNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 60, "precisa_espaco_acima": false}""", arquivo).crop).precoBase)
        assertNull(LeitorCrop.ler("wheat", """{"growth_time_seconds": 60, "precisa_espaco_acima": false, "preco_base": -2}""", arquivo).crop)
    }

    @Test fun precosDasFloresEVegetais() {
        val p = Exemplos.PADROES.associate { it.id to it.precoBase }
        assertEquals(18L, p["red_flower"]); assertEquals(18L, p["hibiscus_pink"])
        assertEquals(28L, p["purple_flower"]); assertEquals(28L, p["anthurium_red"])
        assertEquals(55L, p["rainbow_flower"]); assertEquals(55L, p["dahlia_night"])
        assertEquals(listOf(25L, 38L, 55L, 75L, 100L, 138L, 188L, 275L, 425L, 625L),
            listOf("wheat", "rye", "carrot", "parsnip", "radish", "beetroot", "potato", "strawberry", "blueberry", "cranberry").map { p[it] })
    }
}
