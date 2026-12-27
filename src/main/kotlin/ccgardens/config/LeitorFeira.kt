package ccgardens.config

import ccgardens.feira.ConfigFeira
import ccgardens.feira.ItemFeira
import com.google.gson.JsonElement
import com.google.gson.JsonParser

data class ResultadoFeira(val config: ConfigFeira?, val erros: List<String>)

val Exemplos.FEIRA_JSON: String get() {
    // crop -> peso, preco da semente, estoque minimo e maximo, cota por jogador
    class L(val c: String, val w: Int, val p: Int, val a: Int, val b: Int, val q: Int)
    val linhas = listOf(
        L("wheat", 40, 13, 10, 30, 8), L("rye", 32, 20, 8, 24, 8), L("carrot", 26, 30, 8, 20, 6),
        L("parsnip", 20, 45, 6, 16, 6), L("radish", 16, 55, 5, 12, 5), L("beetroot", 12, 75, 4, 10, 4),
        L("potato", 9, 100, 3, 8, 3), L("strawberry", 6, 150, 2, 5, 2), L("blueberry", 4, 238, 2, 4, 2), L("cranberry", 2, 350, 1, 3, 1),
        L("red_flower", 14, 25, 20, 30, 20), L("yellow_flower", 14, 25, 20, 30, 20), L("blue_flower", 14, 25, 20, 30, 20),
    ).joinToString(",\n") { l -> "    \"${l.c}\": { \"weight\": ${l.w}, \"price\": ${l.p}, \"min_stock\": ${l.a}, \"max_stock\": ${l.b}, \"player_quota\": ${l.q} }" }
    return "{\n  \"interval_minutes\": 10,\n  \"slots\": 5,\n  \"pool\": {\n$linhas\n  }\n}\n"
}

/** `config/jardinagem/feira.json`: a cada intervalo a Feira sorteia `slots` sementes do `pool`. [cropsValidos] sao os crops que existem. */
object LeitorFeira {
    fun ler(texto: String, arquivo: String, cropsValidos: Set<String>): ResultadoFeira {
        val erros = mutableListOf<String>()
        fun erro(m: String) { erros += "$arquivo: $m" }
        val raiz: JsonElement = try { JsonParser.parseString(texto) } catch (e: Exception) {
            return ResultadoFeira(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})"))
        }
        if (!raiz.isJsonObject) return ResultadoFeira(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o = raiz.asJsonObject
        fun num(obj: com.google.gson.JsonObject, c: String, padrao: Long?, min: Long, max: Long, onde: String): Long {
            val v = obj.get(c)
            if (v == null) { if (padrao == null) erro("$onde$c e obrigatorio"); return padrao ?: min }
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erro("$onde$c precisa ser um numero"); return padrao ?: min }
            val n = v.asLong
            if (n < min || n > max) { erro("$onde$c precisa estar entre $min e $max (veio $n)"); return padrao ?: min }
            return n
        }
        val intervalo = num(o, "interval_minutes", 10, 1, 1440, "")
        val vagas = num(o, "slots", 5, 1, 20, "").toInt()
        val pool = mutableListOf<ItemFeira>()
        val p = o.get("pool")
        if (p == null || !p.isJsonObject) erro("falta o objeto pool")
        else for ((crop, e) in p.asJsonObject.entrySet()) {
            if (crop !in cropsValidos) { erro("pool.$crop: esse crop nao existe"); continue }
            if (!e.isJsonObject) { erro("pool.$crop precisa ser um objeto"); continue }
            val eo = e.asJsonObject; val onde = "pool.$crop."
            val peso = num(eo, "weight", null, 1, 1_000_000, onde).toInt()
            val preco = num(eo, "price", null, 1, 1_000_000_000, onde)
            val min = num(eo, "min_stock", null, 1, 100_000, onde).toInt()
            val max = num(eo, "max_stock", null, 1, 100_000, onde).toInt()
            if (max < min) erro("${onde}max_stock nao pode ser menor que min_stock")
            val cota = num(eo, "player_quota", null, 1, 100_000, onde).toInt()
            pool += ItemFeira(crop, peso, preco, min, max, cota)
        }
        if (pool.isEmpty() && erros.isEmpty()) erro("o pool precisa ter pelo menos uma semente")
        return if (erros.isEmpty()) ResultadoFeira(ConfigFeira(intervalo * 60_000, vagas, pool), emptyList()) else ResultadoFeira(null, erros)
    }
}
