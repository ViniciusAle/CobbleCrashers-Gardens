package ccgardens.rede

import java.util.UUID
import java.util.concurrent.CompletableFuture

/** O que a Feira ja vendeu no periodo, para a rede inteira, e quanto cada jogador ja comprou. */
data class FeiraRede(val vendidos: Map<String, Int>, val compras: Map<UUID, Map<String, Int>>)

/** Estoque e cota da Feira no banco da rede. [reservar] e atomico: ou cabe no estoque e na cota, ou nada muda. */
interface RepositorioFeira {
    fun reservar(periodo: Long, jogador: UUID, crop: String, qtd: Int, estoque: Int, cota: Int): CompletableFuture<Boolean>
    fun devolver(periodo: Long, jogador: UUID, crop: String, qtd: Int): CompletableFuture<Unit>
    /** `null` quando nao ha banco da rede (a Feira fica so deste servidor). */
    fun ler(periodo: Long): CompletableFuture<FeiraRede?>
}

object RepositorioFeiraNulo : RepositorioFeira {
    override fun reservar(periodo: Long, jogador: UUID, crop: String, qtd: Int, estoque: Int, cota: Int) = CompletableFuture.completedFuture(true)
    override fun devolver(periodo: Long, jogador: UUID, crop: String, qtd: Int) = CompletableFuture.completedFuture(Unit)
    override fun ler(periodo: Long) = CompletableFuture.completedFuture<FeiraRede?>(null)
}

class RepositorioFeiraMySql(private val banco: BancoRede) : RepositorioFeira {
    override fun reservar(periodo: Long, jogador: UUID, crop: String, qtd: Int, estoque: Int, cota: Int): CompletableFuture<Boolean> = banco.com { c ->
        val antes = c.autoCommit
        c.autoCommit = false
        try {
            c.prepareStatement("INSERT IGNORE INTO gardens_feira (periodo, crop, vendido) VALUES (?, ?, 0)").use { ps -> ps.setLong(1, periodo); ps.setString(2, crop); ps.executeUpdate() }
            c.prepareStatement("INSERT IGNORE INTO gardens_feira_compras (periodo, uuid, crop, n) VALUES (?, ?, ?, 0)").use { ps ->
                ps.setLong(1, periodo); ps.setString(2, jogador.toString()); ps.setString(3, crop); ps.executeUpdate()
            }
            val estoqueOk = c.prepareStatement("UPDATE gardens_feira SET vendido = vendido + ? WHERE periodo = ? AND crop = ? AND vendido + ? <= ?").use { ps ->
                ps.setInt(1, qtd); ps.setLong(2, periodo); ps.setString(3, crop); ps.setInt(4, qtd); ps.setInt(5, estoque); ps.executeUpdate() == 1
            }
            val cotaOk = estoqueOk && c.prepareStatement("UPDATE gardens_feira_compras SET n = n + ? WHERE periodo = ? AND uuid = ? AND crop = ? AND n + ? <= ?").use { ps ->
                ps.setInt(1, qtd); ps.setLong(2, periodo); ps.setString(3, jogador.toString()); ps.setString(4, crop); ps.setInt(5, qtd); ps.setInt(6, cota); ps.executeUpdate() == 1
            }
            if (cotaOk) c.commit() else c.rollback()
            cotaOk
        } catch (e: Throwable) {
            runCatching { c.rollback() }
            throw e
        } finally {
            runCatching { c.autoCommit = antes }
        }
    }

    override fun devolver(periodo: Long, jogador: UUID, crop: String, qtd: Int): CompletableFuture<Unit> = banco.com { c ->
        c.prepareStatement("UPDATE gardens_feira SET vendido = GREATEST(vendido - ?, 0) WHERE periodo = ? AND crop = ?").use { ps ->
            ps.setInt(1, qtd); ps.setLong(2, periodo); ps.setString(3, crop); ps.executeUpdate()
        }
        c.prepareStatement("UPDATE gardens_feira_compras SET n = GREATEST(n - ?, 0) WHERE periodo = ? AND uuid = ? AND crop = ?").use { ps ->
            ps.setInt(1, qtd); ps.setLong(2, periodo); ps.setString(3, jogador.toString()); ps.setString(4, crop); ps.executeUpdate()
        }
        Unit
    }

    override fun ler(periodo: Long): CompletableFuture<FeiraRede?> = banco.com<FeiraRede?> { c ->
        // Periodos antigos nao servem mais.
        c.prepareStatement("DELETE FROM gardens_feira WHERE periodo < ?").use { ps -> ps.setLong(1, periodo - 2); ps.executeUpdate() }
        c.prepareStatement("DELETE FROM gardens_feira_compras WHERE periodo < ?").use { ps -> ps.setLong(1, periodo - 2); ps.executeUpdate() }
        val vendidos = c.prepareStatement("SELECT crop, vendido FROM gardens_feira WHERE periodo = ?").use { ps ->
            ps.setLong(1, periodo); ps.executeQuery().use { rs -> val m = HashMap<String, Int>(); while (rs.next()) m[rs.getString(1)] = rs.getInt(2); m }
        }
        val compras = c.prepareStatement("SELECT uuid, crop, n FROM gardens_feira_compras WHERE periodo = ?").use { ps ->
            ps.setLong(1, periodo)
            ps.executeQuery().use { rs ->
                val m = HashMap<UUID, MutableMap<String, Int>>()
                while (rs.next()) m.getOrPut(UUID.fromString(rs.getString(1))) { HashMap() }[rs.getString(2)] = rs.getInt(3)
                m
            }
        }
        FeiraRede(vendidos, compras)
    }
}

/** A Feira vista pelo [ServicoFeira]: reservas vao direto ao banco; devolucoes passam pela fila com reenvio. */
class RedeFeira(private val repo: RepositorioFeira, private val fila: RedeJogador) {
    fun reservar(periodo: Long, jogador: UUID, crop: String, qtd: Int, estoque: Int, cota: Int) = repo.reservar(periodo, jogador, crop, qtd, estoque, cota)
    fun devolver(periodo: Long, jogador: UUID, crop: String, qtd: Int) { fila.executar { repo.devolver(periodo, jogador, crop, qtd) } }
    fun ler(periodo: Long) = repo.ler(periodo)

    companion object { val LOCAL = RedeFeira(RepositorioFeiraNulo, RedeJogador(RepositorioRedeNulo)) }
}
