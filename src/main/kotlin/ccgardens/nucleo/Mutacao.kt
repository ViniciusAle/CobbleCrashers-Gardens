package ccgardens.nucleo

enum class VisualMut { NENHUM, DOURADO, ESTRANHO }
enum class FonteMut { TEMPO, EVENTO, PROXIMIDADE }

/**
 * Uma mutacao do `mutacoes.json`. [chance] e por rolagem (uma por intervalo). [evento] liga a mutacao a um evento
 * (fonte EVENTO). [gigante] liga a variante grande do modelo; [visual] escolhe a cor (a de maior [prioridade] vence).
 */
data class DefMutacao(
    val id: String, val nome: String, val multiplicador: Double, val visual: VisualMut, val prioridade: Int,
    val fonte: FonteMut, val chance: Double, val evento: String? = null, val gigante: Boolean = false,
    /** So fonte PROXIMIDADE: o padrao, quantos vizinhos prontos e o nivel minimo do dono (coroa). */
    val padrao: PadraoProx? = null, val vizinhos: Int = 1, val nivelMin: Int = 0,
)

data class RegrasMutacao(val intervaloMs: Long, val maxRolagens: Int, val mutacoes: List<DefMutacao>)

/** O que se ve da planta, a partir das mutacoes que ela tem. */
data class Aparencia(val visual: VisualMut, val gigante: Boolean)

data class ResultadoRolagem(val novas: Set<String>, val ultimaRolagem: Long)

/** Janelas de tempo (tempo de jardim) em que cada evento esteve ativo. Serve para as plantas que "viveram" um evento sem ninguem olhar. */
class HistoricoEventos(janelas: Map<String, List<Pair<Long, Long>>> = emptyMap()) {
    private val fechadas = HashMap<String, MutableList<Pair<Long, Long>>>()
    private val abertas = HashMap<String, Long>()

    init { janelas.forEach { (id, l) -> fechadas[id] = l.toMutableList() } }

    fun abrir(evento: String, t: Long) { abertas.putIfAbsent(evento, t) }
    fun fechar(evento: String, t: Long) { abertas.remove(evento)?.let { fechadas.getOrPut(evento) { ArrayList() }.add(it to maxOf(it, t)) } }
    fun ativo(evento: String) = evento in abertas

    /** Abre o que passou a estar ativo e fecha o que deixou de estar, em [t]. */
    fun atualizar(t: Long, ativos: Set<String>) {
        for (id in ativos) abrir(id, t)
        for (id in abertas.keys.toList()) if (id !in ativos) fechar(id, t)
    }

    fun janelas(evento: String): List<Pair<Long, Long>> = fechadas[evento].orEmpty()
    fun todasJanelas(): Map<String, List<Pair<Long, Long>>> = fechadas.mapValues { it.value.toList() }
    fun abertasDesde(): Map<String, Long> = abertas.toMap()

    /** Quantos ms do intervalo [de, ate] o evento esteve ativo. */
    fun sobreposicaoMs(evento: String, de: Long, ate: Long): Long {
        if (ate <= de) return 0
        var total = 0L
        for ((a, b) in fechadas[evento].orEmpty()) total += maxOf(0L, minOf(b, ate) - maxOf(a, de))
        abertas[evento]?.let { total += maxOf(0L, ate - maxOf(it, de)) }
        return total
    }

    /** Esquece janelas que terminaram antes de [antes]. */
    fun podar(antes: Long) { fechadas.values.forEach { l -> l.removeAll { it.second < antes } } }
}

object Mutacoes {
    /**
     * Rolagens de mutacao por tempo e evento desde `ultimaRolagem`, contando so o tempo com agua. Cada mutacao de TEMPO
     * rola uma vez por intervalo; a de EVENTO, uma vez por intervalo em que o evento esteve ativo (pela soma das janelas).
     * No maximo [RegrasMutacao.maxRolagens] por mutacao (catch-up). [multChance] multiplica a chance (mulch, ajuda). [condicao] diz se a vizinhanca atende a mutacao de PROXIMIDADE agora.
     */
    fun rolar(
        p: Planta, agora: Long, regras: RegrasMutacao, hist: HistoricoEventos,
        multChance: (DefMutacao) -> Double, condicao: (DefMutacao) -> Boolean = { true }, sorteio: () -> Double,
    ): ResultadoRolagem {
        val de = maxOf(p.ultimaRolagem, p.plantadoEm)
        if (agora <= de) return ResultadoRolagem(emptySet(), p.ultimaRolagem)
        val ateAgua = minOf(agora, p.aguaAte)
        val novas = LinkedHashSet<String>()
        var consumido = false
        for (m in regras.mutacoes) {
            if (m.id in p.mutacoes) continue
            val ativoMs = when (m.fonte) {
                FonteMut.TEMPO -> maxOf(0L, ateAgua - de)
                FonteMut.EVENTO -> m.evento?.let { hist.sobreposicaoMs(it, de, ateAgua) } ?: 0L
                FonteMut.PROXIMIDADE -> if (condicao(m)) maxOf(0L, ateAgua - de) else 0L
            }
            val rolagens = minOf(regras.maxRolagens.toLong(), ativoMs / regras.intervaloMs).toInt()
            val chance = (m.chance * multChance(m)).coerceIn(0.0, 1.0)
            repeat(rolagens) { if (m.id !in novas && sorteio() < chance) novas += m.id }
            if (rolagens > 0) consumido = true
        }
        // avanca so o que foi contado: intervalos inteiros desde `de`; se estourou o teto, pula para `agora` (o resto se perde)
        val inteiros = (agora - de) / regras.intervaloMs
        val ultima = if (inteiros > regras.maxRolagens) agora else de + inteiros * regras.intervaloMs
        return ResultadoRolagem(novas, if (consumido || inteiros > 0) ultima else p.ultimaRolagem)
    }

    fun aparencia(ids: Set<String>, todas: Map<String, DefMutacao>): Aparencia {
        val ms = ids.mapNotNull { todas[it] }
        val visual = ms.filter { it.visual != VisualMut.NENHUM }.maxByOrNull { it.prioridade }?.visual ?: VisualMut.NENHUM
        return Aparencia(visual, ms.any { it.gigante })
    }

    fun multiplicadores(ids: Set<String>, todas: Map<String, DefMutacao>): List<Double> = ids.mapNotNull { todas[it]?.multiplicador }
}
