package ccgardens.config

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ConfigVivaTest {
    private fun viva(raiz: Path, aplicados: MutableList<CropsCarregados>) = ConfigViva({ CarregadorCrops.carregar(raiz) }, { aplicados += it })

    @Test fun validarNaoAplicaNada() {
        val raiz = Files.createTempDirectory("jardinagem"); val aplicados = ArrayList<CropsCarregados>()
        assertEquals(emptyList(), viva(raiz, aplicados).validar()); assertTrue(aplicados.isEmpty())
    }

    @Test fun recarregarSemErroAplicaAConfigNova() {
        val raiz = Files.createTempDirectory("jardinagem"); val aplicados = ArrayList<CropsCarregados>()
        val v = viva(raiz, aplicados)
        assertEquals(emptyList(), v.recarregar()); assertEquals(1, aplicados.size)
        Files.createDirectories(raiz.resolve("crops")); raiz.resolve("crops/wheat.json").writeText("""{"growth_time_seconds": 42, "precisa_espaco_acima": false}""")
        assertEquals(emptyList(), v.recarregar())
        assertEquals(42_000L, aplicados.last().crops.getValue("wheat").crescimentoMs)
    }

    @Test fun recarregarComErroNaoAplicaEMantemAUltimaValida() {
        val raiz = Files.createTempDirectory("jardinagem"); val aplicados = ArrayList<CropsCarregados>()
        val v = viva(raiz, aplicados); v.recarregar()
        val boa = aplicados.last()
        raiz.resolve("crops/wheat.json").writeText("""{"growth_time_seconds": -1}""")
        val erros = v.recarregar()
        assertTrue(erros.isNotEmpty() && erros.all { it.contains("wheat.json") }, erros.toString())
        assertEquals(1, aplicados.size); assertSame(boa, aplicados.last())
    }

    @Test fun errosDeArquivosDiferentesVemJuntos() {
        val raiz = Files.createTempDirectory("jardinagem"); val aplicados = ArrayList<CropsCarregados>()
        val v = viva(raiz, aplicados); v.recarregar()
        raiz.resolve("crops/wheat.json").writeText("""{"growth_time_seconds": -1}""")
        raiz.resolve("feira.json").writeText("nao e json")
        val erros = v.validar()
        assertTrue(erros.any { it.contains("wheat.json") } && erros.any { it.contains("feira.json") }, erros.toString())
    }
}
