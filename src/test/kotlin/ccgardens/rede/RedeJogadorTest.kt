package ccgardens.rede

import java.sql.Connection
import java.sql.DriverManager
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Banco so de teste: H2 em memoria no modo MySQL, uma conexao por trabalho. */
class BancoH2(nome: String) : BancoRede {
    private val url = "jdbc:h2:mem:$nome;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=10000"
    private val ex = Executors.newFixedThreadPool(4) { r -> Thread(r, "h2").also { it.isDaemon = true } }
    init { DriverManager.getConnection(url).use { GardensSchema.criar(it) } }
    override fun <T> com(trabalho: (Connection) -> T): CompletableFuture<T> =
        CompletableFuture.supplyAsync({ DriverManager.getConnection(url).use { trabalho(it) } }, ex)
}

class RepositorioRedeMySqlTest {
    private val ana = UUID(0, 1)
    private val repo = RepositorioRedeMySql(BancoH2("repo"))

    @Test fun jogadorNovoVemVazio() { assertEquals(PerfilRede.VAZIO, repo.carregar(UUID(9, 9)).get()) }

    @Test fun xpSomaEntreRealms() {
        repo.somarXp(ana, 30).get(); repo.somarXp(ana, 12).get()
        assertEquals(42L, repo.carregar(ana).get().xp)
    }

    @Test fun descobertasEMarcosNaoDuplicam() {
        val b = UUID(0, 2)
        repo.descobrir(b, setOf("wheat|normal", "wheat|golden")).get(); repo.descobrir(b, setOf("wheat|normal")).get()
        repo.resgatar(b, 25).get(); repo.resgatar(b, 25).get()
        val p = repo.carregar(b).get()
        assertEquals(setOf("wheat|normal", "wheat|golden"), p.descobertas); assertEquals(setOf(25), p.resgatados)
    }

    @Test fun resetarIndexApagaSoOIndex() {
        val c = UUID(0, 3)
        repo.somarXp(c, 5).get(); repo.descobrir(c, setOf("a|normal")).get(); repo.resgatar(c, 10).get()
        repo.resetarIndex(c).get()
        assertEquals(PerfilRede(5, emptySet(), emptySet()), repo.carregar(c).get())
    }

    @Test fun semearNuncaBaixaOXpEJuntaOIndex() {
        val d = UUID(0, 4)
        repo.somarXp(d, 100).get(); repo.descobrir(d, setOf("a|normal")).get()
        repo.semear(mapOf(d to 40L), mapOf(d to setOf("b|normal")), mapOf(d to setOf(50))).get()
        val p = repo.carregar(d).get()
        assertEquals(100L, p.xp); assertEquals(setOf("a|normal", "b|normal"), p.descobertas); assertEquals(setOf(50), p.resgatados)
        repo.semear(mapOf(d to 500L), emptyMap(), emptyMap()).get()
        assertEquals(500L, repo.carregar(d).get().xp)
    }
}

class RedeJogadorTest {
    private val ana = UUID(0, 1)

    /** Repositorio que falha enquanto [fora] e conta o XP somado. */
    private class Instavel : RepositorioRede {
        var fora = true; var xp = 0L
        private fun <T> res(v: T): CompletableFuture<T> = if (fora) CompletableFuture.failedFuture(IllegalStateException("fora")) else CompletableFuture.completedFuture(v)
        override fun carregar(jogador: UUID) = res(PerfilRede.VAZIO)
        override fun somarXp(jogador: UUID, delta: Long): CompletableFuture<Unit> { if (!fora) xp += delta; return res(Unit) }
        override fun descobrir(jogador: UUID, chaves: Set<String>) = res(Unit)
        override fun resgatar(jogador: UUID, marco: Int) = res(Unit)
        override fun resetarIndex(jogador: UUID) = res(Unit)
        override fun semear(xps: Map<UUID, Long>, descobertas: Map<UUID, Set<String>>, resgatados: Map<UUID, Set<Int>>) = res(Unit)
    }

    @Test fun falhaFicaNaFilaEReenviaQuandoOBancoVolta() {
        val repo = Instavel(); val avisos = ArrayList<Int>()
        val rede = RedeJogador(repo) { _, n -> avisos += n }
        rede.somarXp(ana, 10); rede.somarXp(ana, 5)
        assertEquals(2, rede.pendencias()); assertEquals(listOf(1, 2), avisos)
        rede.reenviar(); assertEquals(2, rede.pendencias(), "banco ainda fora: volta para a fila")
        repo.fora = false
        rede.reenviar()
        assertEquals(0, rede.pendencias()); assertEquals(15L, repo.xp)
    }

    @Test fun xpZeroNaoEnvia() { val repo = Instavel(); val rede = RedeJogador(repo); rede.somarXp(ana, 0); assertEquals(0, rede.pendencias()) }

    @Test fun semBancoNaoHaPerfilNemFila() {
        val rede = RedeJogador(RepositorioRedeNulo)
        assertNull(rede.carregar(ana).get()); rede.somarXp(ana, 9); assertTrue(rede.pendencias() == 0)
    }
}
