package ccgardens.nucleo

import java.util.UUID

/** Onde uma planta esta: dimensao e posicao do bloco empacotada (`BlockPos.asLong`). */
data class PosicaoPlanta(val dimensao: String, val pos: Long)

/**
 * Quantas plantas cada dono tem e onde, sem varrer chunks descarregados (a contagem do limite de plantas le daqui).
 * Cada posicao tem um dono so. Puro; o Minecraft so guarda e le as [entradas].
 */
class IndicePlantas {
    private val donos = HashMap<PosicaoPlanta, UUID>()
    private val porDono = HashMap<UUID, MutableSet<PosicaoPlanta>>()

    fun adicionar(dono: UUID, p: PosicaoPlanta) {
        remover(p)
        donos[p] = dono
        porDono.getOrPut(dono) { HashSet() }.add(p)
    }

    /** Tira a planta do indice; devolve o dono que tinha, ou null se nao estava la. */
    fun remover(p: PosicaoPlanta): UUID? {
        val dono = donos.remove(p) ?: return null
        porDono[dono]?.let { it.remove(p); if (it.isEmpty()) porDono.remove(dono) }
        return dono
    }

    fun donoDe(p: PosicaoPlanta): UUID? = donos[p]
    fun contar(dono: UUID): Int = porDono[dono]?.size ?: 0
    fun posicoes(dono: UUID): Set<PosicaoPlanta> = porDono[dono]?.toSet() ?: emptySet()
    fun temVaga(dono: UUID, limite: Int): Boolean = contar(dono) < limite
    fun entradas(): List<Pair<UUID, PosicaoPlanta>> = donos.map { (p, d) -> d to p }

    companion object {
        fun deEntradas(entradas: Iterable<Pair<UUID, PosicaoPlanta>>) = IndicePlantas().also { i -> entradas.forEach { (d, p) -> i.adicionar(d, p) } }
    }
}
