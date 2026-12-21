package ccgardens.config

import ccgardens.nucleo.AreaRega
import ccgardens.nucleo.DefRegador
import ccgardens.nucleo.Regadores
import ccgardens.nucleo.RegrasAjuda
import com.google.gson.JsonElement
import com.google.gson.JsonParser

/** `config/jardinagem/geral.json`: valores que valem para o jardim todo. */
data class Geral(
    val regadorCapacidade: Int = 20,
    val ajudaJogadores: Int = 5,
    val ajudaHidratacaoMax: Int = 2,
    val ajudaNivelMinimo: Int = 3,
    val ajudaBonusPercent: Int = 50,
    val moedaVenda: String = "coins",
    /** Teto do multiplicador total do preco (estrelas x mutacoes); 0 = sem teto. */
    val tetoMultiplicadorPreco: Int = 50,
    /** Capacidade e area de cada tier do regador (brass, iron, gold, diamond). */
    val regadores: Map<String, DefRegador> = Regadores.padroes(),
) {
    fun regrasAjuda() = RegrasAjuda(ajudaJogadores, ajudaHidratacaoMax, ajudaNivelMinimo)
}

data class ResultadoGeral(val geral: Geral?, val erros: List<String>)

object LeitorGeral {
    /** Todos os campos sao opcionais (padrao da [Geral]); os que vierem precisam ser numeros nao negativos (a capacidade e os jogadores, maiores que 0). */
    fun ler(texto: String, arquivo: String): ResultadoGeral {
        val erros = mutableListOf<String>()
        fun erro(m: String) { erros += "$arquivo: $m" }
        val raiz: JsonElement = try { JsonParser.parseString(texto) } catch (e: Exception) {
            return ResultadoGeral(null, listOf("$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})"))
        }
        if (!raiz.isJsonObject) return ResultadoGeral(null, listOf("$arquivo: a raiz precisa ser um objeto"))
        val o = raiz.asJsonObject
        val padrao = Geral()
        fun inteiro(campo: String, padrao: Int, minimo: Int): Int {
            val v = o.get(campo) ?: return padrao
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erro("campo $campo precisa ser um numero"); return padrao }
            val n = v.asInt
            if (n < minimo) { erro("campo $campo precisa ser no minimo $minimo (veio $n)"); return padrao }
            return n
        }
        fun texto(campo: String, padrao: String): String {
            val v = o.get(campo) ?: return padrao
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isString || v.asString.isBlank()) { erro("campo $campo precisa ser um texto"); return padrao }
            return v.asString
        }
        val capacidadeLatao = inteiro("regador_capacidade", padrao.regadorCapacidade, 1)
        val regadores = lerRegadores(o.get("regadores"), capacidadeLatao, ::erro)
        val g = Geral(
            capacidadeLatao,
            inteiro("ajuda_jogadores", padrao.ajudaJogadores, 1),
            inteiro("ajuda_hidratacao_max", padrao.ajudaHidratacaoMax, 0),
            inteiro("ajuda_nivel_minimo", padrao.ajudaNivelMinimo, 0),
            inteiro("ajuda_bonus_percent", padrao.ajudaBonusPercent, 0),
            texto("moeda_venda", padrao.moedaVenda),
            inteiro("max_price_multiplier", padrao.tetoMultiplicadorPreco, 0),
            regadores,
        )
        return if (erros.isEmpty()) ResultadoGeral(g, emptyList()) else ResultadoGeral(null, erros)
    }

    /** `regadores`: { "iron": { "capacity": 40, "area": "2x1" }, ... }; o que faltar fica no padrao (o latao usa o regador_capacidade antigo). */
    private fun lerRegadores(v: JsonElement?, capacidadeLatao: Int, erro: (String) -> Unit): Map<String, DefRegador> {
        val out = LinkedHashMap(Regadores.padroes())
        out["brass"] = out.getValue("brass").copy(capacidade = capacidadeLatao)
        if (v == null) return out
        if (!v.isJsonObject) { erro("campo regadores precisa ser um objeto"); return out }
        for ((tier, def) in v.asJsonObject.entrySet()) {
            if (tier !in out) { erro("regadores.$tier: tier desconhecido (use ${Regadores.TIERS.joinToString(", ")})"); continue }
            if (!def.isJsonObject) { erro("regadores.$tier precisa ser um objeto"); continue }
            var cur = out.getValue(tier)
            def.asJsonObject.get("capacity")?.let { c ->
                if (!c.isJsonPrimitive || !c.asJsonPrimitive.isNumber) erro("regadores.$tier.capacity precisa ser um numero")
                else if (c.asInt < 1) erro("regadores.$tier.capacity precisa ser no minimo 1 (veio ${c.asInt})")
                else cur = cur.copy(capacidade = c.asInt)
            }
            def.asJsonObject.get("area")?.let { a ->
                val area = if (a.isJsonPrimitive && a.asJsonPrimitive.isString) AreaRega.deTexto(a.asString) else null
                if (area == null) erro("regadores.$tier.area precisa ser um de ${AreaRega.entries.joinToString(", ") { it.texto }}") else cur = cur.copy(area = area)
            }
            out[tier] = cur
        }
        return out
    }
}
