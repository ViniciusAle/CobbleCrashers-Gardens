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
)

/** O que muda o crescimento de um crop (vem do JSON do crop). */
data class RegrasCrescimento(
    val crescimentoMs: Long,
    val exigeAgua: Boolean,
    val duracaoAguaMs: Long = 1_800_000L,
    val limiteCatchUpMs: Long = SETE_DIAS_MS,
) {
    companion object { const val SETE_DIAS_MS = 7L * 24 * 3600 * 1000 }
}
