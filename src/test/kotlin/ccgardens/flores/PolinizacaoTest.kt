package ccgardens.flores

import ccgardens.nucleo.Planta
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PolinizacaoTest {
    private val cfg = ConfigFlores(
        flores = mapOf("r" to DefFlor("r", 60_000, 3), "y" to DefFlor("y", 60_000, 3), "o" to DefFlor("o", 120_000, 2), "b" to DefFlor("b", 60_000, 3), "x" to DefFlor("x", 60_000, 3)),
        cruzamentos = listOf(Cruzamento("r", "y", "o", 1), Cruzamento("o", "b", "x", 2)),
        chanceHibrida = 0.5, xpCruzamento = 25,
    )
    private val dono = UUID(0, 1)
    private fun planta(crop: String = "r", ultimo: Long = 0, usos: Int = 0, por: String? = null) = Planta(crop, dono, 0, 0, polenUltimo = ultimo, polenUsos = usos, polinizadaPor = por)

    @Test fun cruzamentoNaoDependeDaOrdem() {
        assertEquals("o", cfg.cruzar("r", "y")?.resultado); assertEquals("o", cfg.cruzar("y", "r")?.resultado)
        assertEquals(2, cfg.cruzar("b", "o")?.geracao); assertEquals("x", cfg.cruzar("b", "o")?.resultado)
    }

    @Test fun parSemEntradaOuIgualNaoCruza() {
        assertNull(cfg.cruzar("r", "b")); assertNull(cfg.cruzar("r", "r")); assertNull(cfg.cruzar("r", "naoexiste"))
    }

    @Test fun sementeSemPolinizacaoEhSempreAPropria() {
        for (d in listOf(0.0, 0.3, 0.99)) assertEquals("r", Polinizacao.semente(cfg, "r", null, d))
    }

    @Test fun sementeHibridaSaiSeARolagemFicaAbaixoDaChance() {
        assertEquals("o", Polinizacao.semente(cfg, "r", "y", 0.49))
        assertEquals("r", Polinizacao.semente(cfg, "r", "y", 0.5), "no limite fica a propria")
        assertEquals("r", Polinizacao.semente(cfg, "r", "y", 0.9))
    }

    @Test fun chanceDoParTrocaAChanceGeral() {
        val c = cfg.copy(cruzamentos = listOf(Cruzamento("r", "y", "o", 1, chance = 0.02)))
        assertEquals("o", Polinizacao.semente(c, "r", "y", 0.01)); assertEquals("r", Polinizacao.semente(c, "r", "y", 0.03))
    }

    @Test fun polinizadaPorFlorSemCruzamentoDaAPropria() = assertEquals("r", Polinizacao.semente(cfg, "r", "b", 0.0))

    @Test fun polenProntoSoDepoisDoIntervaloEDeMadura() {
        val d = cfg.flores["r"]!!
        assertTrue(Polinizacao.polenPronto(planta(), d, 1_000, madura = true), "nunca coletou")
        assertFalse(Polinizacao.polenPronto(planta(), d, 1_000, madura = false))
        assertFalse(Polinizacao.polenPronto(planta(ultimo = 100_000), d, 150_000, madura = true))
        assertTrue(Polinizacao.polenPronto(planta(ultimo = 100_000), d, 160_000, madura = true))
        assertEquals(10_000L, Polinizacao.faltaPolenMs(planta(ultimo = 100_000), d, 150_000))
        assertEquals(0L, Polinizacao.faltaPolenMs(planta(ultimo = 100_000), d, 999_000))
    }

    @Test fun coletarContaUsoEMurchaNoUltimo() {
        val d = cfg.flores["r"]!!
        var p = planta()
        p = Polinizacao.coletar(p, 10_000); assertEquals(1, p.polenUsos); assertEquals(10_000L, p.polenUltimo); assertFalse(Polinizacao.murchou(p, d))
        p = Polinizacao.coletar(p, 80_000); p = Polinizacao.coletar(p, 150_000)
        assertEquals(3, p.polenUsos); assertTrue(Polinizacao.murchou(p, d))
    }

    @Test fun polinizarMarcaAFlorEUmaVezSo() {
        val p = Polinizacao.polinizar(planta("y"), "r"); assertEquals("r", p.polinizadaPor)
        assertEquals("o", Polinizacao.semente(cfg, "y", p.polinizadaPor, 0.0))
    }

    @Test fun verificaPolinizacaoPossivel() {
        assertEquals(PolinizacaoErro.MESMA_FLOR, Polinizacao.podePolinizar(cfg, "r", planta("r")))
        assertEquals(PolinizacaoErro.NAO_CRUZA, Polinizacao.podePolinizar(cfg, "r", planta("b")))
        assertEquals(PolinizacaoErro.JA_POLINIZADA, Polinizacao.podePolinizar(cfg, "r", planta("y", por = "o")))
        assertNull(Polinizacao.podePolinizar(cfg, "r", planta("y")))
    }
}
