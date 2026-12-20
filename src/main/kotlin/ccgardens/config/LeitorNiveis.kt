package ccgardens.config

import ccgardens.nucleo.ChancesEstrela
import ccgardens.nucleo.DefNivel
import ccgardens.nucleo.Niveis
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class ResultadoNiveis(val niveis: Niveis?, val erros: List<String>)

/** O `niveis.json` que o mod cria quando nao existe: a tabela padrao, para o admin editar. */
val Exemplos.NIVEIS_JSON: String get() {
    val n = Niveis.padrao()
    val e = n.estrelas
    val linhas = n.tabela.joinToString(",\n") { d ->
        "    { \"nivel\": ${d.nivel}, " + (d.xpParaProximo?.let { "\"xp_para_proximo\": $it, " } ?: "") + "\"limite_plantas\": ${d.limitePlantas} }"
    }
    return "{\n  \"estrelas\": { \"base_2\": ${e.base2}, \"base_3\": ${e.base3}, \"por_nivel_2\": ${e.porNivel2}, \"por_nivel_3\": ${e.porNivel3} },\n  \"niveis\": [\n$linhas\n  ]\n}\n"
}

/** Le o niveis.json acumulando todos os erros. */
object LeitorNiveis {
    fun ler(texto: String, arquivo: String): ResultadoNiveis {
        val erros = mutableListOf<String>()
        fun erro(m: String) { erros += "$arquivo: $m" }
        val raiz: JsonElement = try { JsonParser.parseString(texto) } catch (e: Exception) {
            return ResultadoNiveis(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})"))
        }
        if (!raiz.isJsonObject) return ResultadoNiveis(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o = raiz.asJsonObject

        val padrao = Niveis.padrao().estrelas
        val eo: JsonObject? = o.get("estrelas")?.let { if (it.isJsonObject) it.asJsonObject else { erro("campo estrelas precisa ser um objeto"); null } }
        fun chance(campo: String, padrao: Double): Double {
            val v = eo?.get(campo) ?: return padrao
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erro("campo estrelas.$campo precisa ser um numero"); return padrao }
            val d = v.asDouble
            if (d < 0.0 || d > 1.0) { erro("campo estrelas.$campo precisa estar entre 0 e 1 (veio $d)"); return padrao }
            return d
        }
        val estrelas = ChancesEstrela(chance("base_2", padrao.base2), chance("base_3", padrao.base3), chance("por_nivel_2", padrao.porNivel2), chance("por_nivel_3", padrao.porNivel3))

        val lista = o.get("niveis")
        val tabela = mutableListOf<DefNivel>()
        if (lista == null || !lista.isJsonArray || lista.asJsonArray.size() == 0) erro("campo niveis precisa ser uma lista com pelo menos um nivel")
        else {
            val itens = lista.asJsonArray
            itens.forEachIndexed { i, el ->
                val onde = "niveis[$i]"
                if (!el.isJsonObject) { erro("$onde precisa ser um objeto"); return@forEachIndexed }
                val d = el.asJsonObject
                val nivel = d.get("nivel")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt
                if (nivel == null) erro("$onde: campo nivel ausente ou nao numerico")
                else if (nivel != i + 1) erro("$onde: nivel precisa ser ${i + 1} (veio $nivel); os niveis vao de 1 em 1")
                val ultimo = i == itens.size() - 1
                val xpEl = d.get("xp_para_proximo")
                var xp: Long? = null
                if (ultimo) { if (xpEl != null) erro("$onde: o ultimo nivel nao tem xp_para_proximo") }
                else if (xpEl == null || !xpEl.isJsonPrimitive || !xpEl.asJsonPrimitive.isNumber) erro("$onde: campo xp_para_proximo ausente ou nao numerico")
                else { xp = xpEl.asLong; if (xp <= 0) erro("$onde: xp_para_proximo precisa ser maior que 0 (veio $xp)") }
                val lim = d.get("limite_plantas")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt
                if (lim == null) erro("$onde: campo limite_plantas ausente ou nao numerico") else if (lim <= 0) erro("$onde: limite_plantas precisa ser maior que 0 (veio $lim)")
                if (nivel != null && lim != null) tabela += DefNivel(nivel, xp, lim)
            }
        }
        return if (erros.isEmpty()) ResultadoNiveis(Niveis(tabela, estrelas), emptyList()) else ResultadoNiveis(null, erros)
    }
}
