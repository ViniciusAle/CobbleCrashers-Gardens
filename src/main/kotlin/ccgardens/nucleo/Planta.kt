package ccgardens.nucleo

import java.util.UUID

/**
 * Os dados de uma planta, sem nada do Minecraft. Todo tempo e "tempo de jardim" em milissegundos (ver [Relogio]).
 * [crescimentoMs] e quanto a planta ja cresceu; [aguaAte] e ate quando a agua dura (so conta se o crop exige agua).
 */
data class Planta(
    val crop: String,
    val dono: UUID,
    val plantadoEm: Long,
    val ultimaAtualizacao: Long,
    val crescimentoMs: Long = 0,
    val aguaAte: Long = 0,
    val ajudantes: Set<UUID> = emptySet(),
    val bonusAjuda: Boolean = false,
    /** Ids das mutacoes que a planta ja ganhou (cada uma so uma vez). */
    val mutacoes: Set<String> = emptySet(),
    /** Ate quando (tempo de jardim) as rolagens de mutacao ja foram feitas. */
    val ultimaRolagem: Long = 0,
    /** Id do mulch aplicado (ex.: "growth"), ou null. */
    val mulch: String? = null,
    /** Flores: quando (tempo de jardim) o polen foi coletado pela ultima vez (0 = nunca) e quantas vezes ja foi. */
    val polenUltimo: Long = 0,
    val polenUsos: Int = 0,
    /** Flores: id da flor cujo polen esta nesta (so serve para a proxima semente), ou null. */
    val polinizadaPor: String? = null,
)

/** O que muda o crescimento de um crop (vem do JSON do crop). */
data class RegrasCrescimento(
    val crescimentoMs: Long,
    val exigeAgua: Boolean,
    val duracaoAguaMs: Long = 1_800_000L,
    val limiteCatchUpMs: Long = SETE_DIAS_MS,
    /** 2.0 = cresce duas vezes mais rapido (mulch growth). */
    val velocidade: Double = 1.0,
) {
    companion object { const val SETE_DIAS_MS = 7L * 24 * 3600 * 1000 }
}
