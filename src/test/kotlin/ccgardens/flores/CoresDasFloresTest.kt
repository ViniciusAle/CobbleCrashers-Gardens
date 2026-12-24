package ccgardens.flores

import ccclient.api.gardens.GardenLimits
import ccgardens.config.CarregadorCrops
import ccgardens.config.Exemplos
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** As 56 flores do ccclient no servidor: todas plantaveis, e toda cor nova sai de um cruzamento. */
class CoresDasFloresTest {
    private val carregado = CarregadorCrops.carregar(Files.createTempDirectory("jardinagem"))
    private val originais = listOf("red_flower", "yellow_flower", "blue_flower", "orange_flower", "green_flower", "purple_flower", "rainbow_flower")

    @Test fun todaFlorDoClienteEPlantavelETemPolen() {
        assertEquals(emptyList(), carregado.erros)
        for (id in ccclient.gardens.Flores.IDS) {
            assertTrue(id in carregado.crops, "$id sem crop")
            assertTrue(id in carregado.flores.flores, "$id sem polen")
        }
    }

    @Test fun todaCorEAlcancavelAPartirDasTresBases() {
        val tenho = mutableSetOf("red_flower", "yellow_flower", "blue_flower")
        do {
            val novas = carregado.flores.cruzamentos.filter { it.a in tenho && it.b in tenho && it.resultado !in tenho }.map { it.resultado }
            tenho += novas
        } while (novas.isNotEmpty())
        assertEquals(ccclient.gardens.Flores.IDS.toSet(), tenho)
    }

    @Test fun cadaCorTemUmaReceitaEmCadeiaNaEspecie() {
        val c = carregado.flores
        assertEquals("hibiscus_pink", c.cruzar("red_flower", "orange_flower")?.resultado)
        assertEquals("hibiscus_coral", c.cruzar("hibiscus_pink", "red_flower")?.resultado)
        assertEquals("hibiscus_blue", c.cruzar("hibiscus_lilac", "red_flower")?.resultado)
        assertEquals("dahlia_pastel", c.cruzar("rainbow_flower", "red_flower")?.resultado)
        assertEquals(6 + 49, c.cruzamentos.size)
        // um par so pode ter um resultado
        assertEquals(c.cruzamentos.size, c.cruzamentos.map { setOf(it.a, it.b) }.toSet().size)
    }

    @Test fun corNovaValeOMesmoQueAOriginalDaEspecie() {
        val crops = carregado.crops
        for ((cor, original) in listOf("hibiscus_blue" to "red_flower", "pansy_black" to "orange_flower", "dahlia_night" to "rainbow_flower")) {
            assertEquals(crops.getValue(original).copy(id = cor), crops.getValue(cor))
            assertEquals(carregado.flores.flores.getValue(original).copy(id = cor), carregado.flores.flores.getValue(cor))
        }
    }

    @Test fun nomesAcompanhamOsDoCliente() {
        assertEquals("Ibisco vermelho", Exemplos.nomeDe("red_flower"))
        assertEquals("Ibisco rosa", Exemplos.nomeDe("hibiscus_pink"))
        assertEquals("Dália noite", Exemplos.nomeDe("dahlia_night"))
        assertEquals(originais.size + 49, Exemplos.PADROES.map { it.nome }.distinct().size - 10)
    }

    @Test fun oIndexCabeTodasAsPlantas() {
        assertTrue(carregado.crops.size <= GardenLimits.INDEX_ROWS, "${carregado.crops.size} plantas, a tela aceita ${GardenLimits.INDEX_ROWS}")
    }
}
