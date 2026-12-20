package ccgardens.flores

import ccgardens.nucleo.Planta

/** Uma flor: de quanto em quanto tempo ela volta a ter polen e quantas coletas aguenta antes de murchar. */
data class DefFlor(val id: String, val intervaloPolenMs: Long, val usosMax: Int)

/** [a] + [b] da [resultado]; [geracao] 1 = cruza duas flores base, 2 = cruza duas da geracao 1 (a cor final). A ordem de a e b nao importa. [chance] (opcional) troca a `hybrid_chance` so neste par. */
data class Cruzamento(val a: String, val b: String, val resultado: String, val geracao: Int, val chance: Double? = null)

data class ConfigFlores(val flores: Map<String, DefFlor>, val cruzamentos: List<Cruzamento>, val chanceHibrida: Double, val xpCruzamento: Long) {
    fun cruzar(a: String, b: String): Cruzamento? =
        if (a == b) null else cruzamentos.firstOrNull { (it.a == a && it.b == b) || (it.a == b && it.b == a) }

    companion object { val VAZIA = ConfigFlores(emptyMap(), emptyList(), 0.5, 0) }
}

enum class PolinizacaoErro { MESMA_FLOR, NAO_CRUZA, JA_POLINIZADA }

/** As regras de polen e cruzamento, sem nada do Minecraft. Tempo em "tempo de jardim" (ms). */
object Polinizacao {
    fun polenPronto(p: Planta, def: DefFlor, agora: Long, madura: Boolean): Boolean =
        madura && (p.polenUltimo == 0L || agora - p.polenUltimo >= def.intervaloPolenMs)

    fun faltaPolenMs(p: Planta, def: DefFlor, agora: Long): Long =
        if (p.polenUltimo == 0L) 0 else (def.intervaloPolenMs - (agora - p.polenUltimo)).coerceAtLeast(0)

    fun coletar(p: Planta, agora: Long): Planta = p.copy(polenUltimo = agora, polenUsos = p.polenUsos + 1)

    fun murchou(p: Planta, def: DefFlor) = p.polenUsos >= def.usosMax

    fun polinizar(p: Planta, polenDe: String): Planta = p.copy(polinizadaPor = polenDe)

    /** Null se o polen de [polenDe] pode ser usado em [alvo]. */
    fun podePolinizar(cfg: ConfigFlores, polenDe: String, alvo: Planta): PolinizacaoErro? = when {
        alvo.polinizadaPor != null -> PolinizacaoErro.JA_POLINIZADA
        alvo.crop == polenDe -> PolinizacaoErro.MESMA_FLOR
        cfg.cruzar(polenDe, alvo.crop) == null -> PolinizacaoErro.NAO_CRUZA
        else -> null
    }

    /** A semente que a colheita da flor [propria] da: a propria, ou a hibrida se foi polinizada e [rolagem] (0 a 1) ficou abaixo da chance. */
    fun semente(cfg: ConfigFlores, propria: String, polinizadaPor: String?, rolagem: Double): String {
        val c = polinizadaPor?.let { cfg.cruzar(it, propria) } ?: return propria
        return if (rolagem < (c.chance ?: cfg.chanceHibrida)) c.resultado else propria
    }
}
