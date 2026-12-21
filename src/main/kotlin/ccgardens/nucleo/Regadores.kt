package ccgardens.nucleo

/** A area que um regador molha ao regar uma planta. */
enum class AreaRega(val texto: String) {
    UM("1x1"), DOIS("2x1"), TRES_LINHA("3x1"), TRES_X_TRES("3x3");

    companion object { fun deTexto(t: String): AreaRega? = entries.firstOrNull { it.texto == t } }
}

/** Um tier de regador: quanta agua guarda e a area que molha. */
data class DefRegador(val capacidade: Int, val area: AreaRega)

object Regadores {
    /** Os tiers pela ordem: latao (o regador antigo), ferro, ouro, diamante. */
    val TIERS = listOf("brass", "iron", "gold", "diamond")

    fun padroes(): Map<String, DefRegador> = linkedMapOf(
        "brass" to DefRegador(20, AreaRega.UM),
        "iron" to DefRegador(40, AreaRega.DOIS),
        "gold" to DefRegador(70, AreaRega.TRES_LINHA),
        "diamond" to DefRegador(120, AreaRega.TRES_X_TRES),
    )

    /**
     * Deslocamentos (x, z) a partir da planta clicada, a clicada sempre primeiro. [dx],[dz] e a direcao horizontal em que o jogador olha
     * (uma unidade em um eixo). 2x1: a clicada e a seguinte nessa direcao; 3x1: a clicada e uma de cada lado, na linha da frente.
     */
    fun deslocamentos(area: AreaRega, dx: Int, dz: Int): List<Pair<Int, Int>> = when (area) {
        AreaRega.UM -> listOf(0 to 0)
        AreaRega.DOIS -> listOf(0 to 0, dx to dz)
        AreaRega.TRES_LINHA -> listOf(0 to 0, -dz to dx, dz to -dx)
        AreaRega.TRES_X_TRES -> listOf(0 to 0) + (-1..1).flatMap { x -> (-1..1).map { z -> x to z } }.filter { it != (0 to 0) }
    }
}
