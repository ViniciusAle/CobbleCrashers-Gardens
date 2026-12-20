package ccgardens.nucleo

/** GRUPO: mesma crop em volta. INTERCALADO: crop diferente em volta. COROA: como o grupo, mas com 2, 4 ou 6 vizinhos e nivel minimo. */
enum class PadraoProx { GRUPO, INTERCALADO, COROA }

/** Um vizinho da grade 3x3. [pronta] = madura e regada (so essas contam). */
data class Vizinho(val crop: String, val pronta: Boolean)

/** As mutacoes de proximidade, puras: o gateway le os 8 blocos em volta e entrega aqui. */
object Vizinhanca {
    /** Os 8 deslocamentos (x, z) da grade 3x3, sem o centro; a planta e os vizinhos ficam na mesma altura. */
    val DESLOCAMENTOS: List<Pair<Int, Int>> = (-1..1).flatMap { x -> (-1..1).map { z -> x to z } }.filter { it != 0 to 0 }

    fun atende(m: DefMutacao, cropAtual: String, vizinhos: List<Vizinho?>, nivelDono: Int): Boolean {
        val padrao = m.padrao ?: return false
        val prontos = vizinhos.filterNotNull().filter { it.pronta }
        return when (padrao) {
            PadraoProx.GRUPO -> prontos.count { it.crop == cropAtual } >= m.vizinhos
            PadraoProx.INTERCALADO -> prontos.count { it.crop != cropAtual } >= m.vizinhos
            PadraoProx.COROA -> nivelDono >= m.nivelMin && prontos.count { it.crop == cropAtual } >= m.vizinhos
        }
    }
}
