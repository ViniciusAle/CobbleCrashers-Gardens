package ccgardens.nucleo

import java.util.UUID

/** O que um marco do Index paga. Coins vao pelo Eco (com chave de idempotencia); itens e comandos o servico entrega. */
sealed interface Recompensa {
    data class Coins(val valor: Long) : Recompensa
    data class Item(val id: String, val qtd: Int) : Recompensa
    /** Comando de admin; `{player}` vira o nome do jogador. */
    data class Comando(val texto: String) : Recompensa
}

data class Marco(val percentual: Int, val recompensas: List<Recompensa>) {
    val coins: Long get() = recompensas.filterIsInstance<Recompensa.Coins>().sumOf { it.valor }
}

/** O que cada jogador ja descobriu e quais marcos ja resgatou. Uma descoberta e "crop|coluna" (coluna = `normal` ou o id de uma mutacao). */
class IndicesJardim(descobertas: Map<UUID, Set<String>> = emptyMap(), resgatados: Map<UUID, Set<Int>> = emptyMap()) {
    private val desc = HashMap<UUID, MutableSet<String>>().also { m -> descobertas.forEach { (k, v) -> m[k] = v.toMutableSet() } }
    private val resg = HashMap<UUID, MutableSet<Int>>().also { m -> resgatados.forEach { (k, v) -> m[k] = v.toMutableSet() } }

    fun descobertas(j: UUID): Set<String> = desc[j].orEmpty()
    fun resgatados(j: UUID): Set<Int> = resg[j].orEmpty()
    fun jogadores(): Set<UUID> = desc.keys + resg.keys

    /** Registra uma colheita: sem mutacao conta a coluna `normal`; com mutacoes, uma descoberta por mutacao. Devolve so as entradas novas. */
    fun registrar(j: UUID, crop: String, mutacoes: Set<String>): List<String> {
        val colunas = if (mutacoes.isEmpty()) listOf(Index.NORMAL) else mutacoes.sorted()
        val set = desc.getOrPut(j) { HashSet() }
        return colunas.map { Index.chave(crop, it) }.filter { set.add(it) }
    }

    fun marcarResgatado(j: UUID, marco: Int): Boolean = resg.getOrPut(j) { HashSet() }.add(marco)

    fun descobrirTudo(j: UUID, crops: Collection<String>, mutacoes: Collection<String>) {
        val set = desc.getOrPut(j) { HashSet() }
        for (c in crops) for (col in listOf(Index.NORMAL) + mutacoes) set += Index.chave(c, col)
    }

    fun resetar(j: UUID) { desc.remove(j); resg.remove(j) }

    /** O banco da rede e a verdade: troca o Index deste jogador pelo que ele tem la. */
    fun carregar(j: UUID, descobertas: Set<String>, resgatados: Set<Int>) { desc[j] = descobertas.toMutableSet(); resg[j] = resgatados.toMutableSet() }
}

object Index {
    const val NORMAL = "normal"

    fun chave(crop: String, coluna: String) = "$crop|$coluna"

    /** Quantas entradas o Index tem: cada crop tem a coluna normal mais uma por mutacao. */
    fun total(crops: Collection<String>, mutacoes: Collection<String>): Int = crops.size * (1 + mutacoes.size)

    /** Quantas das entradas de hoje o jogador achou (entradas de crops ou mutacoes que sairam da config nao contam). */
    fun achadas(descobertas: Set<String>, crops: Collection<String>, mutacoes: Collection<String>): Int {
        val validas = crops.flatMap { c -> (listOf(NORMAL) + mutacoes).map { chave(c, it) } }.toSet()
        return descobertas.count { it in validas }
    }

    /** Porcentagem inteira (arredonda para baixo); 100 so quando achou tudo. */
    fun percentual(descobertas: Set<String>, crops: Collection<String>, mutacoes: Collection<String>): Int {
        val t = total(crops, mutacoes)
        return if (t == 0) 0 else (achadas(descobertas, crops, mutacoes) * 100L / t).toInt()
    }

    enum class Estado { BLOQUEADO, DISPONIVEL, RESGATADO }

    fun estado(pct: Int, marco: Marco, resgatados: Set<Int>): Estado = when {
        marco.percentual in resgatados -> Estado.RESGATADO
        pct >= marco.percentual -> Estado.DISPONIVEL
        else -> Estado.BLOQUEADO
    }
}
