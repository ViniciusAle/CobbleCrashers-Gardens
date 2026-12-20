package ccgardens.config

import java.nio.file.Files
import java.nio.file.Path

/** Os crops lidos e os erros de todos os arquivos juntos. */
data class CropsCarregados(val crops: Map<String, Crop>, val erros: List<String>)

/** Le os arquivos json de `crops/` na pasta de config do jardim. Cria o trigo de exemplo se a pasta de crops estiver vazia. */
object CarregadorCrops {
    fun carregar(raiz: Path): CropsCarregados {
        val pasta = raiz.resolve("crops")
        Files.createDirectories(pasta)
        val arquivos = Files.list(pasta).use { s -> s.filter { it.fileName.toString().endsWith(".json") }.sorted().toList() }
        if (arquivos.isEmpty()) Files.writeString(pasta.resolve("wheat.json"), Exemplos.WHEAT_JSON)
        val crops = LinkedHashMap<String, Crop>()
        val erros = mutableListOf<String>()
        Files.list(pasta).use { s -> s.filter { it.fileName.toString().endsWith(".json") }.sorted().toList() }.forEach { f ->
            val id = f.fileName.toString().removeSuffix(".json")
            val r = try { LeitorCrop.ler(id, Files.readString(f), "crops/${f.fileName}") } catch (e: Exception) { ResultadoCrop(null, listOf("crops/${f.fileName}: nao consegui ler (${e.message})")) }
            r.crop?.let { crops[id] = it }
            erros += r.erros
        }
        return CropsCarregados(crops, erros)
    }
}
