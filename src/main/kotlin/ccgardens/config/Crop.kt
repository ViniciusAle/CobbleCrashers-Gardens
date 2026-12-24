package ccgardens.config

import ccgardens.flores.Especies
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
    val precoBase: Long = 10,
) {
    fun regras() = RegrasCrescimento(crescimentoMs = crescimentoMs, exigeAgua = precisaAgua, duracaoAguaMs = duracaoAguaMs)
}

/** [crop] e null quando [erros] nao esta vazia: um config invalido nao e aplicado. */
data class ResultadoCrop(val crop: Crop?, val erros: List<String>)

/** Os crops que existem no ccclient e os valores de partida (uma proposta; o dono ajusta nos JSON). */
data class PadraoCrop(val id: String, val nome: String, val crescimentoS: Int, val precoBase: Long, val xp: Int, val alto: Boolean)

object Exemplos {
    private val SEM_CORES = listOf(
        PadraoCrop("wheat", "Trigo", 600, 20, 10, true),
        PadraoCrop("rye", "Centeio", 900, 30, 12, true),
        PadraoCrop("carrot", "Cenoura", 1200, 45, 15, false),
        PadraoCrop("parsnip", "Chirívia", 1500, 60, 18, false),
        PadraoCrop("radish", "Rabanete", 1800, 80, 22, false),
        PadraoCrop("beetroot", "Beterraba", 2400, 110, 28, false),
        PadraoCrop("potato", "Batata", 3000, 150, 35, false),
        PadraoCrop("strawberry", "Morango", 3600, 220, 45, false),
        PadraoCrop("blueberry", "Mirtilo", 5400, 340, 60, false),
        PadraoCrop("cranberry", "Oxicoco", 7200, 500, 80, false),
        // flores: base (vermelha, amarela, azul), geracao 1 (misturas) e a cor final
        PadraoCrop("red_flower", "Ibisco vermelho", 600, 40, 12, false),
        PadraoCrop("yellow_flower", "Narciso amarelo", 600, 40, 12, false),
        PadraoCrop("blue_flower", "Hortênsia azul", 600, 40, 12, false),
        PadraoCrop("orange_flower", "Pensamento laranja", 900, 110, 25, false),
        PadraoCrop("green_flower", "Antúrio verde", 900, 110, 25, false),
        PadraoCrop("purple_flower", "Íris roxa", 900, 110, 25, false),
        PadraoCrop("rainbow_flower", "Dália arco-íris", 1800, 400, 60, false),
    )

    /** Os de partida: os 10 cultivos, as 7 flores originais e as 49 cores, cada uma com os valores da original da especie. */
    val PADROES: List<PadraoCrop> = SEM_CORES + Especies.TODAS.flatMap { e ->
        val base = SEM_CORES.first { it.id == e.original }
        e.novas.map { (id, nome) -> base.copy(id = id, nome = nome) }
    }

    fun nomeDe(crop: String): String = PADROES.firstOrNull { it.id == crop }?.nome ?: crop

    /** O JSON que o mod cria quando falta `crops/<id>.json`. Todos precisam de agua (regador). */
    fun cropJson(p: PadraoCrop): String = """
{
  "growth_time_seconds": ${p.crescimentoS},
  "water_duration_seconds": 1800,
  "precisa_agua": true,
  "precisa_espaco_acima": ${p.alto},
  "xp_colheita": ${p.xp},
  "preco_base": ${p.precoBase}
}
""".trimStart()

    val WHEAT_JSON: String get() = cropJson(PADROES.first())
}

/** O geral.json que o mod cria quando nao existe. */
val Exemplos.GERAL_JSON: String get() = """
{
  "regador_capacidade": 20,
  "ajuda_jogadores": 5,
  "ajuda_hidratacao_max": 2,
  "ajuda_nivel_minimo": 3,
  "ajuda_bonus_percent": 50,
  "moeda_venda": "coins",
  "max_price_multiplier": 50,
  "regadores": {
    "brass":   { "capacity": 20,  "area": "1x1" },
    "iron":    { "capacity": 40,  "area": "2x1" },
    "gold":    { "capacity": 70,  "area": "3x1" },
    "diamond": { "capacity": 120, "area": "3x3" }
  }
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
        val preco = numeroPositivo("preco_base", false, 10)
        if (erros.isNotEmpty()) return ResultadoCrop(null, erros)
        return ResultadoCrop(Crop(id, crescimento!! * 1000, agua!! * 1000, precisaAgua!!, espaco!!, xp!!, preco!!), emptyList())
    }
}

val Exemplos.EVENTOS_JSON: String get() = """
{
  "tick_interval_seconds": 60,
  "max_rolls_per_update": 100,
  "event_check_minutes": 10,
  "events": {
    "rain": { "name": "Chuva", "type": "rain", "chance": 0.25, "duration_minutes": 10 },
    "full_moon": { "name": "Lua Cheia", "type": "full_moon", "chance": 0.15, "duration_minutes": 10 },
    "heat_wave": { "name": "Onda de Calor", "type": "heat_wave", "chance": 0.15, "duration_minutes": 10 },
    "wind": { "name": "Ventania", "type": "wind", "chance": 0.20, "duration_minutes": 10 },
    "spring_wind": { "name": "Primaveril", "type": "spring_wind", "chance": 0.10, "duration_minutes": 10 },
    "autumn_wind": { "name": "Outonal", "type": "autumn_wind", "chance": 0.10, "duration_minutes": 10 },
    "summer_wind": { "name": "Veraneio", "type": "summer_wind", "chance": 0.10, "duration_minutes": 10 },
    "winter_wind": { "name": "Invernal", "type": "winter_wind", "chance": 0.10, "duration_minutes": 10 },
    "star_shower": { "name": "Estelar", "type": "star_shower", "chance": 0.05, "duration_minutes": 10 }
  }
}
""".trimStart()

val Exemplos.MUTACOES_JSON: String get() = """
{
  "mutations": {
    "rainy":   { "name": "Chuvosa",       "price_multiplier": 1.5, "source": "event", "event": "rain",      "chance": 0.10 },
    "lunar":   { "name": "Lunar",         "price_multiplier": 2.0, "source": "event", "event": "full_moon", "chance": 0.08 },
    "scorched":{ "name": "Aquecida",      "price_multiplier": 1.8, "source": "event", "event": "heat_wave", "chance": 0.08 },
    "giant":   { "name": "Gigantesco",    "price_multiplier": 3.0, "source": "time", "chance": 0.01, "giant": true },
    "windy":   { "name": "Ventosa",       "price_multiplier": 1.4, "source": "event", "event": "wind",        "chance": 0.10 },
    "spring":  { "name": "Primaveril",    "price_multiplier": 1.6, "source": "event", "event": "spring_wind", "chance": 0.08 },
    "autumnal":{ "name": "Outonal",       "price_multiplier": 1.6, "source": "event", "event": "autumn_wind", "chance": 0.08 },
    "summery": { "name": "Veraneada",     "price_multiplier": 1.8, "source": "event", "event": "summer_wind", "chance": 0.08 },
    "wintry":  { "name": "Invernal",      "price_multiplier": 1.8, "source": "event", "event": "winter_wind", "chance": 0.08 },
    "stellar": { "name": "Estelar",       "price_multiplier": 3.0, "source": "event", "event": "star_shower", "chance": 0.03 },
    "golden":  { "name": "Dourado",       "price_multiplier": 2.5, "source": "time", "chance": 0.005, "visual": "golden", "visual_priority": 10 },
    "sturdy":  { "name": "Robusta",       "price_multiplier": 1.5, "source": "proximity", "pattern": "group", "neighbors": 2, "chance": 0.04 },
    "strange": { "name": "Estranha",      "price_multiplier": 2.0, "source": "proximity", "pattern": "mixed", "neighbors": 1, "chance": 0.03, "visual": "strange", "visual_priority": 5 },
    "crowned": { "name": "Coroada",       "price_multiplier": 2.5, "source": "proximity", "pattern": "crown", "neighbors": 4, "min_level": 3, "chance": 0.02 }
  }
}
""".trimStart()

val Exemplos.MULCHES_JSON: String get() = """
{
  "item_pattern": "cobblemon:{id}_mulch",
  "xp_bonus_cap": 5,
  "mulches": {
    "growth":   { "growth_speed": 2.0 },
    "humid":    { "water_duration_multiplier": 1.5 },
    "rich":     { "stars_chance_multiplier": 1.5 },
    "loamy":    { "xp_bonus_percent": 20 },
    "peat":     { "mutation_chance_multiplier": 1.5 },
    "sandy":    { "golden_chance_multiplier": 2.0 },
    "coarse":   { "giant_chance_multiplier": 2.0 },
    "surprise": { }
  }
}
""".trimStart()
