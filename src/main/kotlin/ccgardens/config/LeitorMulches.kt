package ccgardens.config

import ccgardens.nucleo.EfeitoMulch
import ccgardens.nucleo.Mulches
import com.google.gson.JsonParser

/** [padraoItem] e o id do item do mulch com `{id}` no lugar da variante (o Cobblemon 1.8.4 usa `cobblemon:<variante>_mulch`). [tetoXp] limita o XP extra do loamy. */
data class ConfigMulches(val efeitos: Map<String, EfeitoMulch>, val padraoItem: String = "cobblemon:{id}_mulch", val tetoXp: Long = 5)
data class ResultadoMulches(val config: ConfigMulches?, val erros: List<String>)

object LeitorMulches {
    fun ler(texto: String, arquivo: String): ResultadoMulches {
        val erros = mutableListOf<String>()
        val raiz = try { JsonParser.parseString(texto) } catch (e: Exception) { return ResultadoMulches(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})")) }
        if (!raiz.isJsonObject) return ResultadoMulches(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o = raiz.asJsonObject
        val padroes = Mulches.padrao()
        val efeitos = LinkedHashMap(padroes)
        val padraoItem = o.get("item_pattern")?.takeIf { it.isJsonPrimitive }?.asString ?: "cobblemon:{id}_mulch"
        if ("{id}" !in padraoItem) erros += "$arquivo: item_pattern precisa conter {id}"
        val teto = o.get("xp_bonus_cap")?.let { v ->
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber || v.asLong < 0) { erros += "$arquivo: xp_bonus_cap precisa ser um numero maior ou igual a 0"; 5L } else v.asLong
        } ?: 5L
        val ms = o.get("mulches")
        if (ms != null && !ms.isJsonObject) erros += "$arquivo: mulches precisa ser um objeto"
        else ms?.asJsonObject?.entrySet()?.forEach { (id, e) ->
            val base = padroes[id]
            if (base == null) { erros += "$arquivo: mulch desconhecido '$id' (existem: ${padroes.keys.joinToString()})"; return@forEach }
            if (!e.isJsonObject) { erros += "$arquivo: mulches.$id precisa ser um objeto"; return@forEach }
            val m = e.asJsonObject
            fun dec(campo: String, atual: Double, min: Double): Double {
                val v = m.get(campo) ?: return atual
                if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erros += "$arquivo: mulches.$id.$campo precisa ser um numero"; return atual }
                if (v.asDouble < min) { erros += "$arquivo: mulches.$id.$campo precisa ser no minimo $min (veio ${v.asDouble})"; return atual }
                return v.asDouble
            }
            efeitos[id] = EfeitoMulch(
                velocidade = dec("growth_speed", base.velocidade, 0.1), aguaMult = dec("water_duration_multiplier", base.aguaMult, 0.1),
                estrelasMult = dec("stars_chance_multiplier", base.estrelasMult, 0.0), xpPercent = dec("xp_bonus_percent", base.xpPercent.toDouble(), 0.0).toInt(),
                mutacaoMult = dec("mutation_chance_multiplier", base.mutacaoMult, 0.0), douradoMult = dec("golden_chance_multiplier", base.douradoMult, 0.0),
                giganteMult = dec("giant_chance_multiplier", base.giganteMult, 0.0),
            )
        }
        return if (erros.isEmpty()) ResultadoMulches(ConfigMulches(efeitos, padraoItem, teto), emptyList()) else ResultadoMulches(null, erros)
    }
}
