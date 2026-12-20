package ccgardens.indice

import ccecon.api.Economia
import ccecon.api.EconomiaFalsa
import ccecon.api.Moeda
import ccgardens.nucleo.IndicesJardim
import ccgardens.nucleo.Marco
import ccgardens.nucleo.Recompensa
import java.util.UUID
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServicoIndiceTest {
    private val ana = UUID(0, 1)
    private val eco = EconomiaFalsa().also { it.registrarMoeda(Moeda("coins", "Coins", "C", 0)) }
    private val estado = IndicesJardim()
    private var pct = 60
    private val entregas = ArrayList<Int>()
    private var gravacoes = 0
    private val marcos = listOf(Marco(25, listOf(Recompensa.Coins(500))), Marco(50, listOf(Recompensa.Coins(1500), Recompensa.Item("minecraft:diamond", 2))), Marco(75, listOf(Recompensa.Coins(4000))), Marco(10, listOf(Recompensa.Item("minecraft:apple", 1))))

    private fun servico(e: Economia = eco, ex: Executor = Executor { it.run() }, est: IndicesJardim = estado) =
        ServicoIndice(e, "coins", { marcos }, est, { pct }, { _, m -> entregas += m.percentual }, { gravacoes++ }, ex)

    @Test fun resgataPagaGravaEEntregaUmaVez() {
        val r = servico().resgatar(ana, 50).get()
        assertTrue(r.ok, r.mensagem)
        assertEquals(1500L, eco.saldo(ana, "coins"))
        assertEquals(setOf(50), estado.resgatados(ana)); assertEquals(listOf(50), entregas); assertEquals(1, gravacoes)
    }

    @Test fun naoResgataDuasVezes() {
        val s = servico(); s.resgatar(ana, 25).get()
        val r = s.resgatar(ana, 25).get()
        assertFalse(r.ok); assertEquals(500L, eco.saldo(ana, "coins")); assertEquals(listOf(25), entregas)
    }

    @Test fun marcoAindaNaoAlcancadoOuInexistenteNaoPaga() {
        pct = 40
        assertFalse(servico().resgatar(ana, 50).get().ok)
        assertFalse(servico().resgatar(ana, 33).get().ok)
        assertEquals(0L, eco.saldo(ana, "coins")); assertTrue(entregas.isEmpty() && estado.resgatados(ana).isEmpty())
    }

    @Test fun marcoSoDeItensNaoUsaOEco() {
        val r = servico().resgatar(ana, 10).get()
        assertTrue(r.ok); assertEquals(0L, eco.saldo(ana, "coins")); assertEquals(listOf(10), entregas)
    }

    @Test fun quedaDepoisDePagarEAntesDeGravarNaoPagaDeNovoNoSegundoClique() {
        val perdido = ArrayList<Runnable>()
        val antes = servico(ex = Executor { perdido += it })          // o servidor "cai": a gravacao nunca roda
        antes.resgatar(ana, 50)
        assertEquals(1500L, eco.saldo(ana, "coins"), "o deposito ja aconteceu")
        assertTrue(estado.resgatados(ana).isEmpty() && entregas.isEmpty())
        val depois = servico()                                         // servidor novo, mesmo estado gravado
        val r = depois.resgatar(ana, 50).get()
        assertTrue(r.ok, r.mensagem)
        assertEquals(1500L, eco.saldo(ana, "coins"), "a mesma chave de idempotencia: pagou uma vez so")
        assertEquals(listOf(50), entregas)
    }

    @Test fun pagamentoQueLancaLiberaOResgateParaTentarDeNovo() {
        class Queda : Error("queda")
        val ruim = object : Economia by eco {
            override fun depositar(jogador: UUID, moeda: String, valor: Long, ctx: ccecon.api.Contexto): java.util.concurrent.CompletableFuture<ccecon.api.Resultado> = throw Queda()
        }
        runCatching { servico(e = ruim).resgatar(ana, 25) }
        val r = servico().resgatar(ana, 25).get()
        assertTrue(r.ok, r.mensagem)
    }

    @Test fun cliqueDuploNoMesmoResgateSoPagaUmaVez() {
        val pendentes = ArrayList<Runnable>()
        val s = servico(ex = Executor { pendentes += it })
        val a = s.resgatar(ana, 25); val b = s.resgatar(ana, 25)
        assertTrue(b.isDone && !b.get().ok, "o segundo e recusado na hora")
        pendentes.toList().forEach { it.run() }
        assertTrue(a.get().ok); assertEquals(500L, eco.saldo(ana, "coins"))
    }
}
