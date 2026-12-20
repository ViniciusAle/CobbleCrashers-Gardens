package ccgardens.config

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
        val g = Geral(
            inteiro("regador_capacidade", padrao.regadorCapacidade, 1),
            inteiro("ajuda_jogadores", padrao.ajudaJogadores, 1),
            inteiro("ajuda_hidratacao_max", padrao.ajudaHidratacaoMax, 0),
            inteiro("ajuda_nivel_minimo", padrao.ajudaNivelMinimo, 0),
            inteiro("ajuda_bonus_percent", padrao.ajudaBonusPercent, 0),
            texto("moeda_venda", padrao.moedaVenda),
            inteiro("max_price_multiplier", padrao.tetoMultiplicadorPreco, 0),
        )
        return if (erros.isEmpty()) ResultadoGeral(g, emptyList()) else ResultadoGeral(null, erros)
    }
}
