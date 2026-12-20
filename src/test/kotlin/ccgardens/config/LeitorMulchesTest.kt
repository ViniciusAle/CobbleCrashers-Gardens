package ccgardens.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorMulchesTest {
    @Test fun oExemploEmbutidoEIgualAosPadroes() {
        val r = LeitorMulches.ler(Exemplos.MULCHES_JSON, "mulches.json")
        assertEquals(emptyList(), r.erros)
        assertEquals(ccgardens.nucleo.Mulches.padrao(), r.config!!.efeitos)
        assertEquals("cobblemon:{id}_mulch", r.config!!.padraoItem)
    }

    @Test fun camposNegativosOuDeTipoErradoDaoErro() {
        val r = LeitorMulches.ler("""{"mulches": {"growth": {"growth_speed": 0}, "humid": {"water_duration_multiplier": "x"}}, "item_pattern": "semid"}""", "m.json")
        assertNull(r.config)
        assertEquals(3, r.erros.size, r.erros.toString())
    }

    @Test fun idDeMulchDesconhecidoEIgnoradoComAviso() {
        val r = LeitorMulches.ler("""{"mulches": {"growth": {"growth_speed": 3}, "novo": {}}}""", "m.json")
        assertTrue(r.erros.any { "novo" in it })
    }

    @Test fun naoMencionadoFicaComOPadrao() {
        val r = LeitorMulches.ler("""{"mulches": {"growth": {"growth_speed": 3}}}""", "m.json")
        assertEquals(3.0, r.config!!.efeitos.getValue("growth").velocidade)
        assertEquals(1.5, r.config!!.efeitos.getValue("humid").aguaMult)
    }
}
