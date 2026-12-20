package ccgardens.config

import ccgardens.nucleo.Marco
import ccgardens.nucleo.Recompensa
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** [xpDescoberta]: XP por mutacao descoberta pela primeira vez (so entradas de mutacao, nao a `normal`). */
data class ConfigIndex(val xpDescoberta: Long, val marcos: List<Marco>)
data class ResultadoIndex(val config: ConfigIndex?, val erros: List<String>)

val Exemplos.INDEX_JSON: String get() = """
{
  "discovery_xp": 25,
  "milestones": {
    "25":  { "rewards": [ { "type": "coins", "amount": 500 } ] },
    "50":  { "rewards": [ { "type": "coins", "amount": 1500 }, { "type": "item", "id": "minecraft:diamond", "count": 2 } ] },
    "75":  { "rewards": [ { "type": "coins", "amount": 4000 }, { "type": "item", "id": "minecraft:diamond", "count": 5 } ] },
    "100": { "rewards": [ { "type": "coins", "amount": 10000 }, { "type": "command", "command": "tellraw @a {\"text\":\"{player} completou o Index da Jardinagem!\",\"color\":\"gold\"}" } ] }
  }
}
""".trimStart()

/** `config/jardinagem/index.json`: o XP de descoberta e os marcos (porcentagem -> recompensas). */
object LeitorIndex {
    private val ID_ITEM = Regex("[a-z0-9_.-]+:[a-z0-9_./-]+")

    fun ler(texto: String, arquivo: String): ResultadoIndex {
        val erros = mutableListOf<String>()
        fun erro(m: String) { erros += "$arquivo: $m" }
        val raiz: JsonElement = try { JsonParser.parseString(texto) } catch (e: Exception) {
            return ResultadoIndex(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})"))
        }
        if (!raiz.isJsonObject) return ResultadoIndex(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o = raiz.asJsonObject
        val xpEl = o.get("discovery_xp")
        var xp = 25L
        if (xpEl != null) {
            if (!xpEl.isJsonPrimitive || !xpEl.asJsonPrimitive.isNumber) erro("discovery_xp precisa ser um numero")
            else { xp = xpEl.asLong; if (xp < 0 || xp > 1_000_000) { erro("discovery_xp precisa estar entre 0 e 1000000 (veio $xp)"); xp = 25 } }
        }
        val marcos = mutableListOf<Marco>()
        val ms = o.get("milestones")
        if (ms == null || !ms.isJsonObject) erro("falta o objeto milestones")
        else for ((chave, v) in ms.asJsonObject.entrySet()) {
            val pct = chave.toIntOrNull()
            if (pct == null || pct !in 1..100) { erro("milestones.$chave: a chave precisa ser uma porcentagem de 1 a 100"); continue }
            if (!v.isJsonObject || v.asJsonObject.get("rewards")?.isJsonArray != true) { erro("milestones.$chave: precisa de uma lista rewards"); continue }
            val recs = mutableListOf<Recompensa>()
            for ((i, r) in v.asJsonObject.getAsJsonArray("rewards").withIndex()) {
                val onde = "milestones.$chave.rewards[$i]"
                if (!r.isJsonObject) { erro("$onde precisa ser um objeto"); continue }
                val ro = r.asJsonObject
                fun txt(c: String) = ro.get(c)?.takeIf { it.isJsonPrimitive }?.asString
                fun num(c: String) = ro.get(c)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asLong
                when (val tipo = txt("type")) {
                    "coins" -> { val a = num("amount"); if (a == null || a < 1 || a > 1_000_000_000) erro("$onde.amount precisa estar entre 1 e 1000000000") else recs += Recompensa.Coins(a) }
                    "item" -> {
                        val id = txt("id"); val n = num("count") ?: 1
                        if (id == null || !ID_ITEM.matches(id)) erro("$onde.id precisa ser um id de item (ex.: minecraft:diamond)")
                        else if (n !in 1..64) erro("$onde.count precisa estar entre 1 e 64")
                        else recs += Recompensa.Item(id, n.toInt())
                    }
                    "command" -> { val c = txt("command"); if (c.isNullOrBlank()) erro("$onde.command nao pode ficar vazio") else recs += Recompensa.Comando(c.removePrefix("/")) }
                    else -> erro("$onde.type precisa ser coins, item ou command (veio $tipo)")
                }
            }
            marcos += Marco(pct, recs)
        }
        return if (erros.isEmpty()) ResultadoIndex(ConfigIndex(xp, marcos.sortedBy { it.percentual }), emptyList()) else ResultadoIndex(null, erros)
    }
}
