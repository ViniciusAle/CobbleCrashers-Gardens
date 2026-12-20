package ccgardens.config

import ccgardens.flores.ConfigFlores
import ccgardens.flores.Cruzamento
import ccgardens.flores.DefFlor
import com.google.gson.JsonObject
import com.google.gson.JsonParser

data class ResultadoFlores(val config: ConfigFlores?, val erros: List<String>)

/** Flores base (polen e usos) e a tabela de cruzamentos de exemplo: vermelho, amarelo e azul; as misturas; os complementares dao a cor final. */
val Exemplos.FLORES_JSON: String get() {
    fun f(id: String, min: Int, usos: Int) = "    \"$id\": { \"pollen_interval_minutes\": $min, \"max_uses\": $usos }"
    fun c(a: String, b: String, r: String, g: Int) = "    { \"a\": \"$a\", \"b\": \"$b\", \"result\": \"$r\", \"generation\": $g" + (if (g >= 2) ", \"chance\": 0.02" else "") + " }"
    val flores = listOf(f("red_flower", 5, 6), f("yellow_flower", 5, 6), f("blue_flower", 5, 6), f("orange_flower", 8, 5), f("green_flower", 8, 5), f("purple_flower", 8, 5), f("rainbow_flower", 15, 4))
    val cruz = listOf(c("red_flower", "yellow_flower", "orange_flower", 1), c("yellow_flower", "blue_flower", "green_flower", 1), c("red_flower", "blue_flower", "purple_flower", 1),
        c("orange_flower", "blue_flower", "rainbow_flower", 2), c("green_flower", "red_flower", "rainbow_flower", 2), c("purple_flower", "yellow_flower", "rainbow_flower", 2))
    return "{\n  \"hybrid_chance\": 0.08,\n  \"cross_xp\": 25,\n  \"flowers\": {\n" + flores.joinToString(",\n") + "\n  },\n  \"crosses\": [\n" + cruz.joinToString(",\n") + "\n  ]\n}\n"
}

/** `config/jardinagem/cruzamentos.json`. [cropsValidos] sao os crops que existem; toda flor e todo resultado precisam estar la. */
object LeitorFlores {
    fun ler(texto: String, arquivo: String, cropsValidos: Set<String>): ResultadoFlores {
        val erros = mutableListOf<String>()
        fun erro(m: String) { erros += "$arquivo: $m" }
        val raiz = try { JsonParser.parseString(texto) } catch (e: Exception) { return ResultadoFlores(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})")) }
        if (!raiz.isJsonObject) return ResultadoFlores(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o = raiz.asJsonObject
        fun num(obj: JsonObject, c: String, padrao: Double?, min: Double, max: Double, onde: String): Double {
            val v = obj.get(c)
            if (v == null) { if (padrao == null) erro("$onde$c e obrigatorio"); return padrao ?: min }
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erro("$onde$c precisa ser um numero"); return padrao ?: min }
            val n = v.asDouble
            if (n < min || n > max) { erro("$onde$c precisa estar entre $min e $max (veio $n)"); return padrao ?: min }
            return n
        }
        val chance = num(o, "hybrid_chance", 0.5, 0.0, 1.0, "")
        val xp = num(o, "cross_xp", 25.0, 0.0, 100_000.0, "").toLong()
        val flores = LinkedHashMap<String, DefFlor>()
        val fo = o.get("flowers")
        if (fo == null || !fo.isJsonObject) erro("falta o objeto flowers")
        else for ((id, e) in fo.asJsonObject.entrySet()) {
            if (id !in cropsValidos) { erro("flowers.$id: esse crop nao existe"); continue }
            if (!e.isJsonObject) { erro("flowers.$id precisa ser um objeto"); continue }
            val min = num(e.asJsonObject, "pollen_interval_minutes", null, 1.0, 10_080.0, "flowers.$id.")
            val usos = num(e.asJsonObject, "max_uses", null, 1.0, 1000.0, "flowers.$id.").toInt()
            flores[id] = DefFlor(id, (min * 60_000).toLong(), usos)
        }
        val cruz = mutableListOf<Cruzamento>()
        val co = o.get("crosses")
        if (co != null && !co.isJsonArray) erro("crosses precisa ser uma lista")
        else co?.asJsonArray?.forEachIndexed { i, e ->
            val onde = "crosses[$i]"
            if (!e.isJsonObject) { erro("$onde precisa ser um objeto"); return@forEachIndexed }
            fun txt(c: String): String? = e.asJsonObject.get(c)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
            val a = txt("a"); val b = txt("b"); val r = txt("result")
            if (a == null || b == null || r == null) { erro("$onde precisa de a, b e result (texto)"); return@forEachIndexed }
            for (x in listOf(a, b)) if (x !in flores) erro("$onde: $x nao esta em flowers")
            if (r !in cropsValidos) erro("$onde: o resultado $r nao existe")
            if (a == b) erro("$onde: a e b precisam ser flores diferentes")
            if (cruz.any { (it.a == a && it.b == b) || (it.a == b && it.b == a) }) erro("$onde: o par $a + $b ja existe")
            val ch = if (e.asJsonObject.has("chance")) num(e.asJsonObject, "chance", null, 0.0, 1.0, "$onde.") else null
            cruz += Cruzamento(a, b, r, num(e.asJsonObject, "generation", 1.0, 1.0, 9.0, "$onde."). toInt(), ch)
        }
        return if (erros.isEmpty()) ResultadoFlores(ConfigFlores(flores, cruz, chance, xp), emptyList()) else ResultadoFlores(null, erros)
    }
}
