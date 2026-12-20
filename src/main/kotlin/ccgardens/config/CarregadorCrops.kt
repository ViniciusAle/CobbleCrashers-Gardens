package ccgardens.config

import ccgardens.nucleo.Niveis
import java.nio.file.Files
import java.nio.file.Path

/** Os crops lidos e os erros de todos os arquivos juntos. */
data class CropsCarregados(
    val crops: Map<String, Crop>, val geral: Geral, val niveis: Niveis, val erros: List<String>,
    val eventos: ConfigEventos = ConfigEventos(60_000, 100, emptyList()), val mutacoes: List<ccgardens.nucleo.DefMutacao> = emptyList(),
    val mulches: ConfigMulches = ConfigMulches(ccgardens.nucleo.Mulches.padrao()),
    val index: ConfigIndex = ConfigIndex(25, emptyList()),
    val feira: ccgardens.feira.ConfigFeira = ccgardens.feira.ConfigFeira(600_000, 5, emptyList()),
    val flores: ccgardens.flores.ConfigFlores = ccgardens.flores.ConfigFlores.VAZIA,
)

/** Le a config do jardim: `geral.json` e os arquivos json de `crops/`. Cria os exemplos que faltarem (os 10 crops, o geral e os niveis). Config invalido nao e aplicado (o geral cai nos padroes). */
object CarregadorCrops {
    fun carregar(raiz: Path): CropsCarregados {
        val pasta = raiz.resolve("crops")
        Files.createDirectories(pasta)
        // cria os crops de partida que faltarem; nunca sobrescreve o que o admin editou
        for (p in Exemplos.PADROES) if (!Files.exists(pasta.resolve(p.id + ".json"))) Files.writeString(pasta.resolve(p.id + ".json"), Exemplos.cropJson(p))
        val crops = LinkedHashMap<String, Crop>()
        val erros = mutableListOf<String>()
        Files.list(pasta).use { s -> s.filter { it.fileName.toString().endsWith(".json") }.sorted().toList() }.forEach { f ->
            val id = f.fileName.toString().removeSuffix(".json")
            val r = try { LeitorCrop.ler(id, Files.readString(f), "crops/${f.fileName}") } catch (e: Exception) { ResultadoCrop(null, listOf("crops/${f.fileName}: nao consegui ler (${e.message})")) }
            r.crop?.let { crops[id] = it }
            erros += r.erros
        }
        val arqGeral = raiz.resolve("geral.json")
        if (!Files.exists(arqGeral)) Files.writeString(arqGeral, Exemplos.GERAL_JSON)
        val rg = try { LeitorGeral.ler(Files.readString(arqGeral), "geral.json") } catch (e: Exception) { ResultadoGeral(null, listOf("geral.json: nao consegui ler (${e.message})")) }
        erros += rg.erros
        val arqNiveis = raiz.resolve("niveis.json")
        if (!Files.exists(arqNiveis)) Files.writeString(arqNiveis, Exemplos.NIVEIS_JSON)
        val rn = try { LeitorNiveis.ler(Files.readString(arqNiveis), "niveis.json") } catch (e: Exception) { ResultadoNiveis(null, listOf("niveis.json: nao consegui ler (${e.message})")) }
        erros += rn.erros
        val arqEv = raiz.resolve("eventos.json")
        if (!Files.exists(arqEv)) Files.writeString(arqEv, Exemplos.EVENTOS_JSON)
        val re = try { LeitorEventos.ler(Files.readString(arqEv), "eventos.json") } catch (e: Exception) { ResultadoEventos(null, listOf("eventos.json: nao consegui ler (${e.message})")) }
        erros += re.erros
        val eventos = re.config ?: ConfigEventos(60_000, 100, emptyList())
        val arqMu = raiz.resolve("mutacoes.json")
        if (!Files.exists(arqMu)) Files.writeString(arqMu, Exemplos.MUTACOES_JSON)
        val rm = try { LeitorMutacoes.ler(Files.readString(arqMu), "mutacoes.json", eventos.eventos.map { it.id }.toSet()) } catch (e: Exception) { ResultadoMutacoes(emptyList(), listOf("mutacoes.json: nao consegui ler (${e.message})")) }
        erros += rm.erros
        val arqMul = raiz.resolve("mulches.json")
        if (!Files.exists(arqMul)) Files.writeString(arqMul, Exemplos.MULCHES_JSON)
        val rmu = try { LeitorMulches.ler(Files.readString(arqMul), "mulches.json") } catch (e: Exception) { ResultadoMulches(null, listOf("mulches.json: nao consegui ler (${e.message})")) }
        erros += rmu.erros
        val arqIdx = raiz.resolve("index.json")
        if (!Files.exists(arqIdx)) Files.writeString(arqIdx, Exemplos.INDEX_JSON)
        val ri = try { LeitorIndex.ler(Files.readString(arqIdx), "index.json") } catch (e: Exception) { ResultadoIndex(null, listOf("index.json: nao consegui ler (${e.message})")) }
        erros += ri.erros
        val arqFeira = raiz.resolve("feira.json")
        if (!Files.exists(arqFeira)) Files.writeString(arqFeira, Exemplos.FEIRA_JSON)
        val rf = try { LeitorFeira.ler(Files.readString(arqFeira), "feira.json", crops.keys + Exemplos.PADROES.map { it.id }) } catch (e: Exception) { ResultadoFeira(null, listOf("feira.json: nao consegui ler (${e.message})")) }
        erros += rf.erros
        val arqFlores = raiz.resolve("cruzamentos.json")
        if (!Files.exists(arqFlores)) Files.writeString(arqFlores, Exemplos.FLORES_JSON)
        val rfl = try { LeitorFlores.ler(Files.readString(arqFlores), "cruzamentos.json", crops.keys) } catch (e: Exception) { ResultadoFlores(null, listOf("cruzamentos.json: nao consegui ler (${e.message})")) }
        erros += rfl.erros
        return CropsCarregados(crops, rg.geral ?: Geral(), rn.niveis ?: Niveis.padrao(), erros, eventos, rm.mutacoes, rmu.config ?: ConfigMulches(ccgardens.nucleo.Mulches.padrao()), ri.config ?: ConfigIndex(25, emptyList()), rf.config?.let { c -> c.copy(pool = c.pool.filter { it.crop in crops.keys }) } ?: ccgardens.feira.ConfigFeira(600_000, 5, emptyList()), rfl.config ?: ccgardens.flores.ConfigFlores.VAZIA)
    }
}
