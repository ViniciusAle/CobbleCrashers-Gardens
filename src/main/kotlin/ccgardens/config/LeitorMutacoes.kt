package ccgardens.config

import ccgardens.nucleo.DefMutacao
import ccgardens.nucleo.FonteMut
import ccgardens.nucleo.VisualMut
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser

/** O tipo so escolhe o icone do HUD e a regra (chuva exige ceu aberto); quando o evento acontece e o sorteio de tempo que decide. */
enum class TipoEvento(val json: String) {
    CHUVA("rain"), LUA_CHEIA("full_moon"), ONDA_DE_CALOR("heat_wave"),
    VENTANIA("wind"), VENTO_PRIMAVERA("spring_wind"), VENTO_OUTONO("autumn_wind"), VENTO_VERAO("summer_wind"), VENTO_INVERNO("winter_wind"), CHUVA_DE_ESTRELAS("star_shower"),
}

/** [chance] e a de comecar a cada checagem; quando comeca dura [duracaoMs]. [tipo] so escolhe o icone e a regra (chuva exige ceu aberto). */
data class DefEvento(val id: String, val nome: String, val tipo: TipoEvento, val chance: Double, val duracaoMs: Long = 600_000L)

data class ConfigEventos(val intervaloMs: Long, val maxRolagens: Int, val eventos: List<DefEvento>, val checagemMs: Long = 600_000L)
data class ResultadoEventos(val config: ConfigEventos?, val erros: List<String>)
data class ResultadoMutacoes(val mutacoes: List<DefMutacao>, val erros: List<String>)

private val ID = Regex("[a-z0-9_]{1,32}")

private fun objeto(texto: String, arquivo: String, erros: MutableList<String>): JsonObject? {
    val raiz: JsonElement = try { JsonParser.parseString(texto) } catch (e: Exception) { erros += "$arquivo: JSON invalido (${e.message?.lineSequence()?.firstOrNull()})"; return null }
    if (!raiz.isJsonObject) { erros += "$arquivo: a raiz precisa ser um objeto"; return null }
    return raiz.asJsonObject
}

/** `config/jardinagem/eventos.json`: o intervalo das rolagens e os eventos que existem. */
object LeitorEventos {
    fun ler(texto: String, arquivo: String): ResultadoEventos {
        val erros = mutableListOf<String>()
        val o = objeto(texto, arquivo, erros) ?: return ResultadoEventos(null, erros)
        fun num(obj: JsonObject, campo: String, padrao: Double, min: Double, max: Double, onde: String): Double {
            val v = obj.get(campo) ?: return padrao
            if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erros += "$arquivo: $onde$campo precisa ser um numero"; return padrao }
            val n = v.asDouble
            if (n < min || n > max) { erros += "$arquivo: $onde$campo precisa estar entre $min e $max (veio $n)"; return padrao }
            return n
        }
        val intervalo = num(o, "tick_interval_seconds", 60.0, 1.0, 86_400.0, "")
        val maxRol = num(o, "max_rolls_per_update", 100.0, 1.0, 10_000.0, "").toInt()
        val checagem = num(o, "event_check_minutes", 10.0, 1.0, 1440.0, "")
        val lista = mutableListOf<DefEvento>()
        val evs = o.get("events")
        if (evs == null || !evs.isJsonObject) erros += "$arquivo: falta o objeto events"
        else for ((id, e) in evs.asJsonObject.entrySet()) {
            if (!ID.matches(id)) { erros += "$arquivo: id de evento invalido '$id' (use a-z, 0-9 e _)"; continue }
            if (!e.isJsonObject) { erros += "$arquivo: events.$id precisa ser um objeto"; continue }
            val eo = e.asJsonObject
            val tipoTxt = eo.get("type")?.takeIf { it.isJsonPrimitive }?.asString
            val tipo = TipoEvento.entries.firstOrNull { it.json == tipoTxt }
            if (tipo == null) { erros += "$arquivo: events.$id.type precisa ser ${TipoEvento.entries.joinToString { it.json }} (veio $tipoTxt)"; continue }
            val nome = eo.get("name")?.takeIf { it.isJsonPrimitive }?.asString ?: id
            val chance = num(eo, "chance", 0.2, 0.0, 1.0, "events.$id.")
            val duracao = num(eo, "duration_minutes", 10.0, 1.0, 1440.0, "events.$id.")
            lista += DefEvento(id, nome, tipo, chance, (duracao * 60_000).toLong())
        }
        return if (erros.isEmpty()) ResultadoEventos(ConfigEventos((intervalo * 1000).toLong(), maxRol, lista, (checagem * 60_000).toLong()), emptyList()) else ResultadoEventos(null, erros)
    }
}

/** `config/jardinagem/mutacoes.json`. [eventosValidos] sao os ids de eventos.json (uma mutacao de evento precisa apontar para um deles). */
object LeitorMutacoes {
    fun ler(texto: String, arquivo: String, eventosValidos: Set<String>): ResultadoMutacoes {
        val erros = mutableListOf<String>()
        val o = objeto(texto, arquivo, erros) ?: return ResultadoMutacoes(emptyList(), erros)
        val ms = o.get("mutations")
        if (ms == null || !ms.isJsonObject) return ResultadoMutacoes(emptyList(), erros + "$arquivo: falta o objeto mutations")
        val lista = mutableListOf<DefMutacao>()
        for ((id, e) in ms.asJsonObject.entrySet()) {
            val antes = erros.size
            fun erro(m: String) { erros += "$arquivo: mutations.$id.$m" }
            if (!ID.matches(id)) { erros += "$arquivo: id de mutacao invalido '$id' (use a-z, 0-9 e _)"; continue }
            if (!e.isJsonObject) { erro("precisa ser um objeto"); continue }
            val m = e.asJsonObject
            fun texto(c: String): String? = m.get(c)?.takeIf { it.isJsonPrimitive }?.asString
            fun numero(c: String, padrao: Double?): Double? {
                val v = m.get(c) ?: return padrao.also { if (it == null) erro("$c e obrigatorio") }
                if (!v.isJsonPrimitive || !v.asJsonPrimitive.isNumber) { erro("$c precisa ser um numero"); return padrao }
                return v.asDouble
            }
            val mult = numero("price_multiplier", null)
            if (mult != null && mult <= 0) erro("price_multiplier precisa ser maior que 0 (veio $mult)")
            val chance = numero("chance", 0.0)
            if (chance != null && (chance < 0 || chance > 1)) erro("chance precisa estar entre 0 e 1 (veio $chance)")
            val prio = numero("visual_priority", 0.0)?.toInt() ?: 0
            val visualTxt = texto("visual") ?: "none"
            val visual = when (visualTxt) { "none" -> VisualMut.NENHUM; "golden" -> VisualMut.DOURADO; "strange" -> VisualMut.ESTRANHO; else -> { erro("visual precisa ser none, golden ou strange (veio $visualTxt)"); VisualMut.NENHUM } }
            val fonteTxt = texto("source") ?: "time"
            val fonte = when (fonteTxt) { "time" -> FonteMut.TEMPO; "event" -> FonteMut.EVENTO; "proximity" -> FonteMut.PROXIMIDADE; else -> { erro("source precisa ser time, event ou proximity (veio $fonteTxt)"); FonteMut.TEMPO } }
            val evento = texto("event")
            if (fonte == FonteMut.EVENTO) {
                if (evento == null) erro("event e obrigatorio quando source e event")
                else if (evento !in eventosValidos) erro("event '$evento' nao existe em eventos.json")
            }
            var padrao: ccgardens.nucleo.PadraoProx? = null
            var vizinhos = 1
            var nivelMin = 0
            if (fonte == FonteMut.PROXIMIDADE) {
                val pt = texto("pattern")
                padrao = when (pt) { "group" -> ccgardens.nucleo.PadraoProx.GRUPO; "mixed" -> ccgardens.nucleo.PadraoProx.INTERCALADO; "crown" -> ccgardens.nucleo.PadraoProx.COROA
                    else -> { erro("pattern e obrigatorio para source proximity: group, mixed ou crown (veio $pt)"); null } }
                vizinhos = numero("neighbors", if (padrao == ccgardens.nucleo.PadraoProx.COROA) 4.0 else 1.0)?.toInt() ?: 1
                if (vizinhos !in 1..8) erro("neighbors precisa estar entre 1 e 8 (veio $vizinhos)")
                if (padrao == ccgardens.nucleo.PadraoProx.COROA && vizinhos !in listOf(2, 4, 6)) erro("neighbors da coroa precisa ser 2, 4 ou 6 (veio $vizinhos)")
                nivelMin = numero("min_level", if (padrao == ccgardens.nucleo.PadraoProx.COROA) 3.0 else 0.0)?.toInt() ?: 0
                if (nivelMin < 0) erro("min_level nao pode ser negativo")
            }
            val gig = m.get("giant")?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isBoolean }?.asBoolean ?: false
            if (erros.size == antes) lista += DefMutacao(id, texto("name") ?: id, mult!!, visual, prio, fonte, chance!!, evento, gig, padrao, vizinhos, nivelMin)
        }
        return ResultadoMutacoes(if (erros.isEmpty()) lista else emptyList(), erros)
    }
}

/** Eventos e mutacoes juntos, como o gateway usa. */
data class ConfigMutacoes(val eventos: ConfigEventos, val mutacoes: List<DefMutacao>)
