package ccgardens.rede

import java.sql.Connection
import java.util.UUID
import java.util.concurrent.CompletableFuture

/** O que e do jogador e vale em todos os realms: XP (o nivel sai dele), descobertas do Index e marcos resgatados. */
data class PerfilRede(val xp: Long, val descobertas: Set<String>, val resgatados: Set<Int>) {
    companion object { val VAZIO = PerfilRede(0, emptySet(), emptySet()) }
}

/** Onde o progresso do jogador mora para a rede inteira. Tudo e assincrono e idempotente (menos [somarXp], que e uma soma). */
interface RepositorioRede {
    fun carregar(jogador: UUID): CompletableFuture<PerfilRede>
    fun somarXp(jogador: UUID, delta: Long): CompletableFuture<Unit>
    fun descobrir(jogador: UUID, chaves: Set<String>): CompletableFuture<Unit>
    fun resgatar(jogador: UUID, marco: Int): CompletableFuture<Unit>
    fun resetarIndex(jogador: UUID): CompletableFuture<Unit>
    /** Na partida: sobe o que este servidor ja tinha. O XP maior vence (nunca baixa); descobertas e marcos so se somam. */
    fun semear(xps: Map<UUID, Long>, descobertas: Map<UUID, Set<String>>, resgatados: Map<UUID, Set<Int>>): CompletableFuture<Unit>
}

/** Sem banco da rede: o progresso fica so neste servidor (como antes). */
object RepositorioRedeNulo : RepositorioRede {
    private val pronto = CompletableFuture.completedFuture(Unit)
    override fun carregar(jogador: UUID) = CompletableFuture.completedFuture<PerfilRede>(null)
    override fun somarXp(jogador: UUID, delta: Long) = pronto
    override fun descobrir(jogador: UUID, chaves: Set<String>) = pronto
    override fun resgatar(jogador: UUID, marco: Int) = pronto
    override fun resetarIndex(jogador: UUID) = pronto
    override fun semear(xps: Map<UUID, Long>, descobertas: Map<UUID, Set<String>>, resgatados: Map<UUID, Set<Int>>) = pronto
}

/** O banco do CrashersCore, visto pelo Gardens. */
interface BancoRede {
    fun <T> com(trabalho: (Connection) -> T): CompletableFuture<T>
}

class BancoRedeCore : BancoRede {
    override fun <T> com(trabalho: (Connection) -> T): CompletableFuture<T> =
        com.cobblecrashers.core.api.CrashersCoreApi.comBanco { trabalho(it) }
}

/** Tabelas `gardens_` no banco da rede. */
object GardensSchema {
    val TABELAS = listOf("gardens_perfis", "gardens_index_descobertas", "gardens_index_marcos", "gardens_feira", "gardens_feira_compras")
    private const val OPCOES = " ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
    private val COMANDOS = listOf(
        "CREATE TABLE IF NOT EXISTS gardens_perfis (uuid CHAR(36) NOT NULL, xp BIGINT NOT NULL DEFAULT 0, PRIMARY KEY (uuid))$OPCOES",
        "CREATE TABLE IF NOT EXISTS gardens_index_descobertas (uuid CHAR(36) NOT NULL, chave VARCHAR(96) NOT NULL, PRIMARY KEY (uuid, chave))$OPCOES",
        "CREATE TABLE IF NOT EXISTS gardens_index_marcos (uuid CHAR(36) NOT NULL, marco INT NOT NULL, PRIMARY KEY (uuid, marco))$OPCOES",
        "CREATE TABLE IF NOT EXISTS gardens_feira (periodo BIGINT NOT NULL, crop VARCHAR(32) NOT NULL, vendido INT NOT NULL DEFAULT 0, PRIMARY KEY (periodo, crop))$OPCOES",
        "CREATE TABLE IF NOT EXISTS gardens_feira_compras (periodo BIGINT NOT NULL, uuid CHAR(36) NOT NULL, crop VARCHAR(32) NOT NULL, n INT NOT NULL DEFAULT 0, PRIMARY KEY (periodo, uuid, crop))$OPCOES",
    )

    fun criar(c: Connection) { c.createStatement().use { st -> COMANDOS.forEach { st.execute(it) } } }
}

class RepositorioRedeMySql(private val banco: BancoRede) : RepositorioRede {
    override fun carregar(jogador: UUID): CompletableFuture<PerfilRede> = banco.com { c ->
        val id = jogador.toString()
        val xp = c.prepareStatement("SELECT xp FROM gardens_perfis WHERE uuid = ?").use { ps ->
            ps.setString(1, id); ps.executeQuery().use { rs -> if (rs.next()) rs.getLong(1) else 0L }
        }
        val desc = c.prepareStatement("SELECT chave FROM gardens_index_descobertas WHERE uuid = ?").use { ps ->
            ps.setString(1, id); ps.executeQuery().use { rs -> val s = HashSet<String>(); while (rs.next()) s += rs.getString(1); s }
        }
        val resg = c.prepareStatement("SELECT marco FROM gardens_index_marcos WHERE uuid = ?").use { ps ->
            ps.setString(1, id); ps.executeQuery().use { rs -> val s = HashSet<Int>(); while (rs.next()) s += rs.getInt(1); s }
        }
        PerfilRede(xp, desc, resg)
    }

    override fun somarXp(jogador: UUID, delta: Long): CompletableFuture<Unit> = banco.com { c ->
        c.prepareStatement("INSERT INTO gardens_perfis (uuid, xp) VALUES (?, ?) ON DUPLICATE KEY UPDATE xp = xp + VALUES(xp)").use { ps ->
            ps.setString(1, jogador.toString()); ps.setLong(2, delta); ps.executeUpdate()
        }
        Unit
    }

    override fun descobrir(jogador: UUID, chaves: Set<String>): CompletableFuture<Unit> = banco.com { c ->
        inserirDescobertas(c, mapOf(jogador to chaves))
    }

    override fun resgatar(jogador: UUID, marco: Int): CompletableFuture<Unit> = banco.com { c ->
        inserirMarcos(c, mapOf(jogador to setOf(marco)))
    }

    override fun resetarIndex(jogador: UUID): CompletableFuture<Unit> = banco.com { c ->
        for (t in listOf("gardens_index_descobertas", "gardens_index_marcos")) c.prepareStatement("DELETE FROM $t WHERE uuid = ?").use { ps ->
            ps.setString(1, jogador.toString()); ps.executeUpdate()
        }
        Unit
    }

    override fun semear(xps: Map<UUID, Long>, descobertas: Map<UUID, Set<String>>, resgatados: Map<UUID, Set<Int>>): CompletableFuture<Unit> = banco.com { c ->
        GardensSchema.criar(c)
        c.prepareStatement("INSERT INTO gardens_perfis (uuid, xp) VALUES (?, ?) ON DUPLICATE KEY UPDATE xp = GREATEST(xp, VALUES(xp))").use { ps ->
            for ((j, xp) in xps) { ps.setString(1, j.toString()); ps.setLong(2, xp); ps.addBatch() }
            ps.executeBatch()
        }
        inserirDescobertas(c, descobertas)
        inserirMarcos(c, resgatados)
    }

    private fun inserirDescobertas(c: Connection, mapa: Map<UUID, Set<String>>) {
        c.prepareStatement("INSERT IGNORE INTO gardens_index_descobertas (uuid, chave) VALUES (?, ?)").use { ps ->
            for ((j, chaves) in mapa) for (k in chaves) { ps.setString(1, j.toString()); ps.setString(2, k.take(96)); ps.addBatch() }
            ps.executeBatch()
        }
    }

    private fun inserirMarcos(c: Connection, mapa: Map<UUID, Set<Int>>) {
        c.prepareStatement("INSERT IGNORE INTO gardens_index_marcos (uuid, marco) VALUES (?, ?)").use { ps ->
            for ((j, marcos) in mapa) for (m in marcos) { ps.setString(1, j.toString()); ps.setInt(2, m); ps.addBatch() }
            ps.executeBatch()
        }
    }
}

/**
 * A ponte entre o estado em memoria (rapido, na thread do servidor) e o banco da rede. Cada mudanca local e enviada em
 * segundo plano; se o banco estiver fora, fica numa fila e [reenviar] tenta de novo. O arquivo local continua sendo o
 * reserva: na partida [RepositorioRede.semear] sobe o que o banco ainda nao tem.
 */
class RedeJogador(private val repo: RepositorioRede, private val aoFalhar: (Throwable, Int) -> Unit = { _, _ -> }) {
    private val pendentes = java.util.concurrent.ConcurrentLinkedQueue<() -> CompletableFuture<Unit>>()

    fun carregar(jogador: UUID): CompletableFuture<PerfilRede?> = repo.carregar(jogador).thenApply<PerfilRede?> { it }
    fun semear(xps: Map<UUID, Long>, d: Map<UUID, Set<String>>, r: Map<UUID, Set<Int>>) = repo.semear(xps, d, r)
    fun somarXp(jogador: UUID, delta: Long) { if (delta > 0) enviar { repo.somarXp(jogador, delta) } }
    fun descobrir(jogador: UUID, chaves: Collection<String>) { if (chaves.isNotEmpty()) { val s = chaves.toSet(); enviar { repo.descobrir(jogador, s) } } }
    fun resgatar(jogador: UUID, marco: Int) = enviar { repo.resgatar(jogador, marco) }
    fun resetarIndex(jogador: UUID) = enviar { repo.resetarIndex(jogador) }

    fun pendencias() = pendentes.size

    /** Tenta de novo o que falhou antes (chamar de tempos em tempos). */
    fun reenviar() { repeat(pendentes.size) { pendentes.poll()?.let(::enviar) } }

    /** Roda [op] em segundo plano; se falhar, fica na fila para [reenviar]. */
    fun executar(op: () -> CompletableFuture<Unit>) = enviar(op)

    private fun enviar(op: () -> CompletableFuture<Unit>) {
        val f = try { op() } catch (t: Throwable) { CompletableFuture.failedFuture(t) }
        f.whenComplete { _, e -> if (e != null) { pendentes.add(op); aoFalhar(e, pendentes.size) } }
    }
}
