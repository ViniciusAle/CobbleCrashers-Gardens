package ccgardens.config

import java.nio.file.Files
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CarregadorCropsTest {
    @Test fun pastaVaziaGanhaOsCropsDeExemplo() {
        val raiz = Files.createTempDirectory("jardinagem")
        val r = CarregadorCrops.carregar(raiz)
        assertEquals(emptyList(), r.erros)
        assertEquals(setOf("wheat", "rye", "carrot", "parsnip", "radish", "beetroot", "potato", "strawberry", "blueberry", "cranberry", "red_flower", "yellow_flower", "blue_flower", "orange_flower", "green_flower", "purple_flower", "rainbow_flower") + ccgardens.flores.Especies.TODAS.flatMap { e -> e.novas.map { it.first } }, r.crops.keys)
        assertTrue(raiz.resolve("crops/wheat.json").readText().contains("growth_time_seconds"))
    }

    @Test fun naoSobrescreveOQueOAdminEditou() {
        val raiz = Files.createTempDirectory("jardinagem")
        Files.createDirectories(raiz.resolve("crops"))
        raiz.resolve("crops/wheat.json").writeText("""{"growth_time_seconds": 30, "precisa_espaco_acima": false}""")
        val r = CarregadorCrops.carregar(raiz)
        assertEquals(30_000L, r.crops.getValue("wheat").crescimentoMs)
        assertEquals(66, r.crops.size, "os outros crops de partida foram criados")
    }

    @Test fun arquivoInvalidoVaiParaOsErrosENaoEntra() {
        val raiz = Files.createTempDirectory("jardinagem")
        Files.createDirectories(raiz.resolve("crops"))
        raiz.resolve("crops/wheat.json").writeText("""{"growth_time_seconds": -1}""")
        val r = CarregadorCrops.carregar(raiz)
        assertTrue("wheat" !in r.crops.keys)
        assertEquals(65, r.crops.size)
        assertTrue(r.erros.size >= 2, r.erros.toString())
        assertTrue(r.erros.all { it.contains("wheat.json") })
    }

    @Test fun criaOGeralDeExemploELe() {
        val raiz = Files.createTempDirectory("jardinagem")
        val r = CarregadorCrops.carregar(raiz)
        assertEquals(20, r.geral.regadorCapacidade)
        assertTrue(raiz.resolve("geral.json").readText().contains("regador_capacidade"))
    }

    @Test fun geralInvalidoCaiNosPadroesEVaiParaOsErros() {
        val raiz = Files.createTempDirectory("jardinagem")
        raiz.resolve("geral.json").writeText("""{"regador_capacidade": -3}""")
        val r = CarregadorCrops.carregar(raiz)
        assertEquals(20, r.geral.regadorCapacidade)
        assertTrue(r.erros.any { it.contains("geral.json") })
    }

    @Test fun criaOsNiveisDeExemploEOsLe() {
        val raiz = Files.createTempDirectory("jardinagem")
        val r = CarregadorCrops.carregar(raiz)
        assertEquals(20, r.niveis.tabela.size)
        assertTrue(raiz.resolve("niveis.json").readText().contains("limite_plantas"))
    }

    @Test fun niveisInvalidosCaemNoPadraoEVaoParaOsErros() {
        val raiz = Files.createTempDirectory("jardinagem")
        raiz.resolve("niveis.json").writeText("""{"niveis": []}""")
        val r = CarregadorCrops.carregar(raiz)
        assertEquals(20, r.niveis.tabela.size)
        assertTrue(r.erros.any { it.contains("niveis.json") })
    }
}
