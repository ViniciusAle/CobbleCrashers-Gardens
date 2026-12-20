package ccgardens.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorNiveisTest {
    private val arq = "niveis.json"
    private val ok = """
        {"estrelas": {"base_2": 0.1, "base_3": 0.02, "por_nivel_2": 0.01, "por_nivel_3": 0.005},
         "niveis": [
           {"nivel": 1, "xp_para_proximo": 100, "limite_plantas": 5},
           {"nivel": 2, "xp_para_proximo": 300, "limite_plantas": 10},
           {"nivel": 3, "limite_plantas": 15}]}
    """

    @Test fun leUmaTabelaValida() {
        val r = LeitorNiveis.ler(ok, arq)
        assertEquals(emptyList(), r.erros)
        val n = r.niveis!!
        assertEquals(3, n.tabela.size)
        assertEquals(10, n.limite(2))
        assertNull(n.tabela[2].xpParaProximo)
    }

    @Test fun oExemploEmbutidoEValidoEIgualAoPadrao() {
        val r = LeitorNiveis.ler(Exemplos.NIVEIS_JSON, arq)
        assertEquals(emptyList(), r.erros)
        assertEquals(ccgardens.nucleo.Niveis.padrao(), r.niveis)
    }

    @Test fun acumulaErros() {
        val r = LeitorNiveis.ler("""{"estrelas": {"base_2": 2.0}, "niveis": [
            {"nivel": 1, "xp_para_proximo": -5, "limite_plantas": 0},
            {"nivel": 3, "xp_para_proximo": 10, "limite_plantas": 5}]}""", arq)
        assertNull(r.niveis)
        assertTrue(r.erros.size >= 4, r.erros.toString())
        assertTrue(r.erros.all { it.startsWith("$arq: ") })
    }

    @Test fun ultimoNivelNaoPodeTerXpParaProximoEOsOutrosPrecisam() {
        val r = LeitorNiveis.ler("""{"niveis": [{"nivel": 1, "limite_plantas": 5}, {"nivel": 2, "limite_plantas": 6}]}""", arq)
        assertNull(r.niveis)
        assertTrue(r.erros.any { "xp_para_proximo" in it })
    }

    @Test fun listaVaziaOuAusenteEErro() {
        assertNull(LeitorNiveis.ler("""{"niveis": []}""", arq).niveis)
        assertNull(LeitorNiveis.ler("{}", arq).niveis)
    }

    @Test fun jsonQuebrado() {
        assertEquals(1, LeitorNiveis.ler("{x", arq).erros.size)
    }
}
