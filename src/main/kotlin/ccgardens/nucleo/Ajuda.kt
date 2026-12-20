package ccgardens.nucleo

import java.util.UUID

/** Travas da ajuda dos vizinhos (tudo vem do geral.json). */
data class RegrasAjuda(val jogadoresNecessarios: Int, val hidratacaoMaxima: Int, val nivelMinimo: Int)

/** Quem ja ajudou esta planta e se o bonus ja foi ganho (uma vez por planta, ate a colheita). */
data class EstadoAjuda(val ajudantes: Set<UUID> = emptySet(), val bonus: Boolean = false)

object Ajuda {
    /**
     * [regador] regou a planta de [dono] quando ela estava com [hidratacaoAntes]. So conta quem nao e o dono, esta no nivel
     * minimo, regou com a planta em [RegrasAjuda.hidratacaoMaxima] ou menos, e ainda nao tinha ajudado. Ao chegar ao numero
     * de ajudantes o bonus e ganho e ninguem mais e registrado.
     */
    fun registrar(e: EstadoAjuda, dono: UUID, regador: UUID, hidratacaoAntes: Int, nivelRegador: Int, regras: RegrasAjuda): EstadoAjuda {
        if (e.bonus || regador == dono || regador in e.ajudantes) return e
        if (hidratacaoAntes > regras.hidratacaoMaxima || nivelRegador < regras.nivelMinimo) return e
        val novos = e.ajudantes + regador
        return EstadoAjuda(novos, bonus = novos.size >= regras.jogadoresNecessarios)
    }
}
