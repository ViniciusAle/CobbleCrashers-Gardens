package ccgardens.config

import ccgardens.nucleo.RegrasCrescimento
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** A configuracao de um crop (`config/jardinagem/crops/<id>.json`). Tempos em milissegundos. */
data class Crop(
    val id: String,
    val crescimentoMs: Long,
    val duracaoAguaMs: Long,
    val precisaAgua: Boolean,
    val precisaEspacoAcima: Boolean,
    val xpColheita: Long = 10,
) {
    fun regras() = RegrasCrescimento(crescimentoMs = crescimentoMs, exigeAgua = precisaAgua, duracaoAguaMs = duracaoAguaMs)
}

/** [crop] e null quando [erros] nao esta vazia: um config invalido nao e aplicado. */
data class ResultadoCrop(val crop: Crop?, val erros: List<String>)

object Exemplos {
    /** O trigo que o mod cria quando nao existe `crops/wheat.json`. Cresce so com agua (regador). */
    val WHEAT_JSON = """
{
  "growth_time_seconds": 600,
  "water_duration_seconds": 1800,
  "precisa_agua": true,
  "precisa_espaco_acima": true,
  "xp_colheita": 10
}
""".trimStart()
}

/** O geral.json que o mod cria quando nao existe. */
val Exemplos.GERAL_JSON: String get() = """
{
  "regador_capacidade": 20,
  "ajuda_jogadores": 5,
  "ajuda_hidratacao_max": 2,
  "ajuda_nivel_minimo": 3,
  "ajuda_bonus_percent": 50
}
""".trimStart()

/** Le o JSON de um crop acumulando **todos** os erros (nao para no primeiro), cada um com o arquivo e o campo. */
object LeitorCrop {
    private const val PADRAO_AGUA_S = 1800L

    fun ler(id: String, texto: String, arquivo: String): ResultadoCrop {
        val erros = mutableListOf<String>()
        fun erro(msg: String) { erros += "$arquivo: $msg" }

        val raiz: JsonElement = try { JsonParser.parseString(texto) } catch (e: Exception) {
            return ResultadoCrop(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})"))
        }
        if (!raiz.isJsonObject) return ResultadoCrop(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o: JsonObject = raiz.asJsonObject

        fun numeroPositivo(campo: String, obrigatorio: Boolean, padrao: Long): Long? {
            val v = o.get(campo)
            if (v == null || v.isJsonNull) { if (obrigatorio) erro("campo $campo ausente"); return if (obrigatorio) null else padrao }
            val n = if (v.isJsonPrimitive && v.asJsonPrimitive.isNumber) v.asLong else run { erro("campo $campo precisa ser um numero"); return null }
            if (n <= 0) { erro("campo $campo precisa ser maior que 0 (veio $n)"); return null }
            return n
        }
        fun booleano(campo: String, obrigatorio: Boolean, padrao: Boolean): Boolean? {
            val v = o.get(campo)
            if (v == null || v.isJsonNull) { if (obrigatorio) erro("campo $campo ausente"); return if (obrigatorio) null else padrao }
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isBoolean) { erro("campo $campo precisa ser verdadeiro ou falso"); return null }
            return v.asBoolean
        }

        val crescimento = numeroPositivo("growth_time_seconds", true, 0)
        val agua = numeroPositivo("water_duration_seconds", false, PADRAO_AGUA_S)
        val precisaAgua = booleano("precisa_agua", false, false)
        val espaco = booleano("precisa_espaco_acima", true, false)
        val xp = numeroPositivo("xp_colheita", false, 10)
        if (erros.isNotEmpty()) return ResultadoCrop(null, erros)
        return ResultadoCrop(Crop(id, crescimento!! * 1000, agua!! * 1000, precisaAgua!!, espaco!!, xp!!), emptyList())
    }
}
