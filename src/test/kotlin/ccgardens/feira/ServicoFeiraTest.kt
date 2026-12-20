package ccgardens.feira

import ccecon.api.Autor
import ccecon.api.Contexto
import ccecon.api.Economia
import ccecon.api.EconomiaFalsa
import ccecon.api.Moeda
import ccecon.api.Resultado
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ServicoFeiraTest {
    private val ana = UUID(0, 1)
    private val beto = UUID(0, 2)
    private val eco = EconomiaFalsa().also { it.registrarMoeda(Moeda("coins", "Coins", "C", 0)) }
    private val cfg = ConfigFeira(10 * 60_000L, 1, listOf(ItemFeira("wheat", 1, 10, 3, 3, 2)))   // 1 vaga, sempre trigo: 3 em estoque, cota 2, preco 10
    private var agora = 5 * 60_000L
    private val avisos = ArrayList<String>()
    private var gravacoes = 0

    private class Inv : PortaEntrega {
        val itens = HashMap<UUID, Int>(); var cheio = false; var offline = false
        override fun cabe(jogador: UUID, crop: String, qtd: Int) = !cheio
        override fun entregar(jogador: UUID, crop: String, qtd: Int): Boolean { if (cheio || offline) return false; itens.merge(jogador, qtd, Int::plus); return true }
    }
    private val inv = Inv()

    private fun dar(j: UUID, v: Long) { eco.depositar(j, "coins", v, Contexto("teste", "setup", "setup:$j:$v", Autor.MOD)).get() }
    private fun servico(e: Economia = eco, est: EstadoFeira = estado, ex: Executor = Executor { it.run() }) =
        ServicoFeira(e, "coins", { cfg }, { 1L }, { agora }, est, inv, { gravacoes++ }, { avisos += it }, ex)
    private val estado = EstadoFeira()

    @Test fun compraCobraEntregaEBaixaEstoqueECota() {
        dar(ana, 100)
        val r = servico().comprar(ana, "wheat", 2).get()
        assertTrue(r.ok, r.mensagem)
        assertEquals(80L, eco.saldo(ana, "coins")); assertEquals(2, inv.itens[ana]); assertTrue(estado.pedidos.isEmpty())
        assertEquals(1, estado.let { 3 - it.vendido("wheat") })
    }

    @Test fun cotaPorJogadorEEstoqueGlobal() {
        dar(ana, 100); dar(beto, 100)
        val s = servico()
        assertTrue(s.comprar(ana, "wheat", 2).get().ok)
        assertFalse(s.comprar(ana, "wheat", 1).get().ok, "cota de 2 esgotada")
        assertTrue(s.comprar(beto, "wheat", 1).get().ok)
        assertFalse(s.comprar(beto, "wheat", 1).get().ok, "estoque de 3 esgotado")
        assertEquals("Esgotado.", s.comprar(beto, "wheat", 1).get().mensagem)
    }

    @Test fun duasComprasDoUltimoItemSoUmaPassa() {
        dar(ana, 100); dar(beto, 100)
        val pendentes = ArrayList<Runnable>()
        val s = servico(ex = Executor { pendentes += it })
        s.comprar(ana, "wheat", 2)       // reserva 2 de 3
        val b = s.comprar(beto, "wheat", 2)   // so resta 1
        assertTrue(b.isDone && !b.get().ok)
        assertEquals("Só restam 1 no estoque.", b.get().mensagem)
    }

    @Test fun inventarioCheioRecusaAntesDeCobrar() {
        dar(ana, 100); inv.cheio = true
        val r = servico().comprar(ana, "wheat", 1).get()
        assertFalse(r.ok); assertEquals("Inventário cheio.", r.mensagem)
        assertEquals(100L, eco.saldo(ana, "coins")); assertEquals(0, estado.vendido("wheat"))
    }

    @Test fun semSaldoSoltaAReserva() {
        dar(ana, 5)
        val r = servico().comprar(ana, "wheat", 1).get()
        assertFalse(r.ok); assertEquals("Saldo insuficiente.", r.mensagem)
        assertEquals(5L, eco.saldo(ana, "coins")); assertEquals(0, estado.vendido("wheat")); assertEquals(0, estado.comprado(ana, "wheat")); assertTrue(estado.pedidos.isEmpty())
    }

    @Test fun naoEntregaDepoisDeCobrarDevolveODinheiroEAReserva() {
        dar(ana, 100)
        val s = servico()
        // o inventario enche entre o "cabe" e a entrega
        val ruim = object : PortaEntrega {
            override fun cabe(jogador: UUID, crop: String, qtd: Int) = true
            override fun entregar(jogador: UUID, crop: String, qtd: Int) = false
        }
        val s2 = ServicoFeira(eco, "coins", { cfg }, { 1L }, { agora }, estado, ruim, { gravacoes++ }, { avisos += it }, Executor { it.run() })
        val r = s2.comprar(ana, "wheat", 2).get()
        assertFalse(r.ok)
        assertEquals(100L, eco.saldo(ana, "coins"), "devolvido"); assertEquals(0, estado.vendido("wheat")); assertTrue(estado.pedidos.isEmpty())
        assertTrue(s.comprar(ana, "wheat", 2).get().ok, "a reserva voltou")
    }

    @Test fun itemNaoOferecidoOuQuantidadeRuimEhRecusado() {
        dar(ana, 100)
        val s = servico()
        assertFalse(s.comprar(ana, "diamante", 1).get().ok)
        assertFalse(s.comprar(ana, "wheat", 0).get().ok)
        assertFalse(s.comprar(ana, "wheat", -3).get().ok)
        assertEquals(100L, eco.saldo(ana, "coins"))
    }

    @Test fun renovaNoNovoPeriodoComEstoqueECotasNovos() {
        dar(ana, 200)
        val s = servico()
        assertTrue(s.comprar(ana, "wheat", 2).get().ok)
        assertFalse(s.comprar(ana, "wheat", 1).get().ok)
        agora += 10 * 60_000L
        assertTrue(s.comprar(ana, "wheat", 2).get().ok, "periodo novo: cota nova")
    }

    @Test fun restanteMsContaAteAProximaRenovacao() {
        agora = 4 * 60_000L; assertEquals(6 * 60_000L, servico().restanteMs())
        agora = 10 * 60_000L; assertEquals(10 * 60_000L, servico().restanteMs())
    }

    @Test fun cadaCompraTemChaveUnicaEntaoNaoHaChaveRepetidaEntreSessoes() {
        dar(ana, 200)
        val s = servico()
        assertTrue(s.comprar(ana, "wheat", 1).get().ok); assertTrue(s.comprar(ana, "wheat", 1).get().ok)
        assertEquals(180L, eco.saldo(ana, "coins"), "as duas foram cobradas")
    }

    @Test fun quedaDepoisDeCobrarEAntesDeEntregarRecuperaSemCobrarDeNovo() {
        dar(ana, 100)
        val perdido = ArrayList<Runnable>()
        servico(ex = Executor { perdido += it }).comprar(ana, "wheat", 2)   // cobrou, mas o servidor caiu antes de entregar
        assertEquals(80L, eco.saldo(ana, "coins")); assertEquals(1, estado.pedidos.size); assertNullOuZero(inv.itens[ana])
        val rel = servico().recuperar()
        assertEquals(1, rel.size)
        assertEquals(80L, eco.saldo(ana, "coins"), "mesma chave: nao cobrou de novo"); assertEquals(2, inv.itens[ana]); assertTrue(estado.pedidos.isEmpty())
    }

    @Test fun reservaSemCobrancaConfirmadaNaQuedaCobraUmaVezNaRecuperacao() {
        dar(ana, 100)
        val c = estado.proximaSeq(); estado.sincronizar(SorteioFeira.periodo(agora, cfg.intervaloMs))
        estado.reservar(ana, "wheat", 1)
        val chave = "ccgardens:feira:${estado.periodo}:$ana:$c"
        estado.pedidos[chave] = PedidoFeira(chave, ana, "wheat", 1, 10, estado.periodo, EstadoPedido.RESERVADO)
        servico().recuperar()
        assertEquals(90L, eco.saldo(ana, "coins")); assertEquals(1, inv.itens[ana])
    }

    @Test fun pagoMasJogadorOfflineFicaPendenteEEntregaQuandoEntra() {
        dar(ana, 100); inv.offline = true
        val perdido = ArrayList<Runnable>()
        servico(ex = Executor { perdido += it }).comprar(ana, "wheat", 1)
        val s = servico(); s.recuperar()
        assertEquals(1, estado.pedidos.size, "pago e pendente"); assertEquals(EstadoPedido.COBRADO, estado.pedidos.values.first().estado)
        inv.offline = false; s.entregarPendentes(ana)
        assertTrue(estado.pedidos.isEmpty()); assertEquals(1, inv.itens[ana])
    }

    private class EcoQueFalha(private val real: Economia, var falhaFuturo: Boolean = false, var falhaDireta: Boolean = false) : Economia by real {
        override fun retirar(jogador: UUID, moeda: String, valor: Long, ctx: Contexto): CompletableFuture<Resultado> {
            if (falhaDireta) throw IllegalStateException("queda")
            if (falhaFuturo) return CompletableFuture.failedFuture(IllegalStateException("timeout"))
            return real.retirar(jogador, moeda, valor, ctx)
        }
    }

    @Test fun excecaoDoEcoNaoSoltaAReservaFicaRESERVADAParaRecuperar() {
        dar(ana, 100)
        val e = EcoQueFalha(eco, falhaFuturo = true)
        val r = servico(e).comprar(ana, "wheat", 1).get()
        assertFalse(r.ok); assertEquals(1, estado.pedidos.size, "pedido continua"); assertEquals(EstadoPedido.RESERVADO, estado.pedidos.values.first().estado)
        assertEquals(1, estado.vendido("wheat"), "estoque continua preso"); assertEquals(1, avisos.size)
        // o Eco volta: a recuperacao cobra uma vez (mesma chave) e entrega
        servico().recuperar()
        assertEquals(90L, eco.saldo(ana, "coins")); assertEquals(1, inv.itens[ana]); assertTrue(estado.pedidos.isEmpty())
    }

    @Test fun excecaoDiretaDoEcoTambemFicaRESERVADA() {
        dar(ana, 100)
        val r = servico(EcoQueFalha(eco, falhaDireta = true)).comprar(ana, "wheat", 1).get()
        assertFalse(r.ok); assertEquals(1, estado.pedidos.size)
    }

    @Test fun recuperacaoSemRespostaDoEcoNaoSoltaNada() {
        dar(ana, 100)
        servico(EcoQueFalha(eco, falhaFuturo = true)).comprar(ana, "wheat", 1)
        servico(EcoQueFalha(eco, falhaFuturo = true)).recuperar()
        assertEquals(1, estado.pedidos.size); assertEquals(1, estado.vendido("wheat"))
    }

    @Test fun mudancaDeConfigRefazAVitrineNoMesmoPeriodo() {
        var c = cfg
        val s = ServicoFeira(eco, "coins", { c }, { 1L }, { agora }, estado, inv, { gravacoes++ }, { avisos += it }, Executor { it.run() })
        assertEquals(10L, s.vitrine().second.first().preco)
        c = cfg.copy(pool = listOf(ItemFeira("wheat", 1, 99, 3, 3, 2)))
        assertEquals(99L, s.vitrine().second.first().preco, "preco novo sem esperar o proximo periodo")
    }

    private fun assertNullOuZero(v: Int?) = assertTrue(v == null || v == 0)
}
