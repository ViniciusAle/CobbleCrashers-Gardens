package ccgardens.flores

import ccgardens.config.Exemplos
import ccgardens.config.FLORES_JSON
import ccgardens.config.LeitorFlores
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorFloresTest {
    private val sete = setOf("red_flower", "yellow_flower", "blue_flower", "orange_flower", "green_flower", "purple_flower", "rainbow_flower", "wheat") + Especies.TODAS.flatMap { e -> e.novas.map { it.first } }

    @Test fun oExemploEValidoECompletoAteACorFinal() {
        val r = LeitorFlores.ler(Exemplos.FLORES_JSON, "cruzamentos.json", sete)
        assertEquals(emptyList(), r.erros)
        val c = r.config!!
        assertEquals(56, c.flores.size)
        assertEquals("orange_flower", c.cruzar("red_flower", "yellow_flower")?.resultado)
        assertEquals("green_flower", c.cruzar("yellow_flower", "blue_flower")?.resultado)
        assertEquals("purple_flower", c.cruzar("red_flower", "blue_flower")?.resultado)
        // geracao 2: complementares dao a cor final
        for ((a, b) in listOf("orange_flower" to "blue_flower", "green_flower" to "red_flower", "purple_flower" to "yellow_flower"))
            assertEquals("rainbow_flower", c.cruzar(a, b)?.resultado, "$a + $b"); 
        assertEquals(2, c.cruzar("orange_flower", "blue_flower")!!.geracao)
        assertEquals(0.08, c.chanceHibrida); assertEquals(0.02, c.cruzar("orange_flower", "blue_flower")?.chance); assertNull(c.cruzar("red_flower", "yellow_flower")?.chance)
        assertTrue(c.flores.values.all { it.usosMax > 0 && it.intervaloPolenMs > 0 })
    }

    @Test fun florOuResultadoDesconhecidoEParDuplicadoDaErro() {
        val r = LeitorFlores.ler("""{"flowers": {"a": {"pollen_interval_minutes": 1, "max_uses": 2}, "b": {"pollen_interval_minutes": 1, "max_uses": 2}},
            "crosses": [{"a": "a", "b": "b", "result": "c", "generation": 1}, {"a": "a", "b": "zzz", "result": "b", "generation": 1}, {"a": "a", "b": "b", "result": "a", "generation": 1}, {"a": "a", "b": "a", "result": "b", "generation": 1}]}""", "c.json", setOf("a", "b", "c"))
        assertNull(r.config); assertTrue(r.erros.size >= 3, r.erros.toString())
    }

    @Test fun valoresForaDosLimitesDaoErro() {
        assertTrue(LeitorFlores.ler("""{"hybrid_chance": 2, "flowers": {"a": {"pollen_interval_minutes": 0, "max_uses": 2}}, "crosses": []}""", "c.json", setOf("a")).erros.size >= 2)
        assertNull(LeitorFlores.ler("nada", "c.json", setOf("a")).config)
    }
}
