package ccgardens.venda

import ccecon.api.EconomiaFalsa
import ccecon.api.Moeda
import ccecon.api.Autor
import ccecon.api.Contexto
import ccecon.api.Resultado
import ccecon.api.Economia
import java.util.UUID
import java.util.concurrent.CompletableFuture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class QuedaSimulada : Error("queda simulada")

/** Colheitas do jogador: (crop, estrelas) -> quantidade. */
class ColheitaFalsa : PortaColheita {
    val itens = HashMap<Pair<UUID, ChaveColheita>, Long>()
    fun dar(j: UUID, crop: String, estrelas: Int, n: Long, mut: String = "") { itens.merge(j to ChaveColheita(crop, estrelas, mut), n, Long::plus) }
    fun total(j: UUID, crop: String, estrelas: Int, mut: String = "") = itens[j to ChaveColheita(crop, estrelas, mut)] ?: 0L
    override fun contar(jogador: UUID, chave: ChaveColheita) = total(jogador, chave.crop, chave.estrelas, chave.mut)
    override fun remover(jogador: UUID, linhas: List<ItemVenda>): Boolean {
        if (linhas.any { contar(jogador, it.chave()) < it.qtd }) return false
        linhas.forEach { itens.merge(jogador to it.chave(), -it.qtd.toLong(), Long::plus) }
        return true
    }
    override fun devolver(jogador: UUID, linhas: List<ItemVenda>): Boolean { linhas.forEach { dar(jogador, it.crop, it.estrelas, it.qtd.toLong(), it.mut) }; return true }
}

class DiarioMemoria : DiarioVenda {
    val linhas = ArrayList<TxVenda>()
    override fun gravar(tx: TxVenda) { linhas += tx }
    override fun ultimos(): List<TxVenda> { val m = LinkedHashMap<String, TxVenda>(); linhas.forEach { m[it.id] = it }; return m.values.toList() }
}

/** Economia que cai (lanca QuedaSimulada) no deposito quando [cair] e verdadeiro. */
class EcoQueCai(private val real: Economia) : Economia by real {
    var cair = false
    override fun depositar(jogador: UUID, moeda: String, valor: Long, ctx: Contexto): CompletableFuture<Resultado> {
        if (cair) throw QuedaSimulada()
        return real.depositar(jogador, moeda, valor, ctx)
    }
}

class VendaTest {
    private val ana = UUID(0, 1)
    private var relogio = 1_000L
    private var ids = 0
    private val avisos = ArrayList<String>()
    private val coins = Moeda("coins", "Coins", "C", 0)

    private val eco = EconomiaFalsa().also { it.registrarMoeda(coins) }
    private val colheita = ColheitaFalsa()
    private val diario = DiarioMemoria()
    private val precos: (ChaveColheita) -> Long? = { k -> if (k.crop == "wheat") 20L * k.estrelas * (if (k.mut == "golden") 2 else 1) else null }

    private fun servico(e: Economia = eco, dia: DiarioVenda = diario) =
        ServicoVenda(e, colheita, precos, "coins", { relogio }, dia, { avisos += it }, Runnable::run, { "tx${ids++}" })

    private fun pedido(id: Int, vararg itens: ItemVenda) = PedidoVenda(ana, "Ana", id, itens.toList())
    private fun trigo(estrelas: Int, qtd: Int, preco: Long) = ItemVenda("wheat", estrelas, qtd, preco)

    @Test fun vendaConcluidaPagaETiraOsItens() {
        colheita.dar(ana, "wheat", 2, 5)
        val r = servico().vender(pedido(1, trigo(2, 3, 40))).get()
        assertTrue(r.ok, r.mensagem)
        assertEquals(120L, r.total)
        assertEquals(120L, eco.saldo(ana, "coins"))
        assertEquals(2L, colheita.total(ana, "wheat", 2))
        assertEquals(EstadoVenda.PAGA, diario.ultimos().single().estado)
    }

    @Test fun vendeVariasLinhasDeUmaVez() {
        colheita.dar(ana, "wheat", 1, 2); colheita.dar(ana, "wheat", 3, 1)
        val r = servico().vender(pedido(1, trigo(1, 2, 20), trigo(3, 1, 60))).get()
        assertEquals(100L, r.total)
        assertEquals(100L, eco.saldo(ana, "coins"))
    }

    @Test fun precoMenorQueOVistoNaoVendeENaoCobra() {
        colheita.dar(ana, "wheat", 2, 5)
        val r = servico().vender(pedido(1, trigo(2, 3, 45))).get()   // a tela mostrou 45, hoje vale 40
        assertFalse(r.ok)
        assertEquals(MotivoVenda.PRECO_MUDOU, r.motivo)
        assertEquals(0L, eco.saldo(ana, "coins"))
        assertEquals(5L, colheita.total(ana, "wheat", 2), "nada saiu do inventario")
        assertEquals(40L, r.precosNovos.single().preco)
    }

    @Test fun precoMaiorQueOVistoVendePeloPrecoAtual() {
        colheita.dar(ana, "wheat", 2, 5)
        val r = servico().vender(pedido(1, trigo(2, 3, 30))).get()
        assertTrue(r.ok); assertEquals(120L, r.total)
    }

    @Test fun semOsItensNaoVende() {
        colheita.dar(ana, "wheat", 2, 1)
        val r = servico().vender(pedido(1, trigo(2, 3, 40))).get()
        assertEquals(MotivoVenda.SEM_ITEM, r.motivo)
        assertEquals(1L, colheita.total(ana, "wheat", 2))
        assertEquals(0L, eco.saldo(ana, "coins"))
    }

    @Test fun pedidoInvalidoERecusado() {
        colheita.dar(ana, "wheat", 1, 5)
        val s = servico()
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, s.vender(pedido(1)).get().motivo, "vazio")
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, s.vender(pedido(2, trigo(1, 0, 20))).get().motivo, "quantidade 0")
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, s.vender(pedido(3, trigo(1, -1, 20))).get().motivo, "quantidade negativa")
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, s.vender(pedido(4, trigo(7, 1, 20))).get().motivo, "estrelas")
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, s.vender(pedido(5, ItemVenda("lixo", 1, 1, 1))).get().motivo, "crop desconhecido")
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, s.vender(pedido(6, trigo(1, 1, 20), trigo(1, 1, 20))).get().motivo, "linha repetida")
        assertEquals(5L, colheita.total(ana, "wheat", 1))
    }

    @Test fun mesmoPedidoDuasVezesPagaUmaSo() {
        colheita.dar(ana, "wheat", 1, 4)
        val s = servico()
        val p = pedido(7, trigo(1, 2, 20))
        assertTrue(s.vender(p).get().ok)
        val de_novo = s.vender(p).get()
        assertFalse(de_novo.ok); assertEquals(MotivoVenda.DUPLICADO, de_novo.motivo)
        assertEquals(40L, eco.saldo(ana, "coins"))
        assertEquals(2L, colheita.total(ana, "wheat", 1))
    }

    @Test fun pagamentoRecusadoDevolveOsItens() {
        colheita.dar(ana, "wheat", 1, 4)
        val estreita = EconomiaFalsa().also { it.registrarMoeda(coins.copy(saldoMaximo = 10)) }
        val r = servico(estreita).vender(pedido(1, trigo(1, 2, 20))).get()   // 40 > saldo maximo 10
        assertFalse(r.ok); assertEquals(MotivoVenda.PAGAMENTO_RECUSADO, r.motivo)
        assertEquals(4L, colheita.total(ana, "wheat", 1), "devolvidos")
        assertEquals(EstadoVenda.DEVOLVIDA, diario.ultimos().single().estado)
    }

    @Test fun quedaEntreRetirarEPagarViraPendenciaEERecuperaNoReinicio() {
        colheita.dar(ana, "wheat", 1, 4)
        val cai = EcoQueCai(eco).also { it.cair = true }
        runCatching { servico(cai).vender(pedido(1, trigo(1, 2, 20))).get() }   // o "servidor" cai aqui
        assertEquals(2L, colheita.total(ana, "wheat", 1), "itens ja saiam do inventario")
        assertEquals(0L, eco.saldo(ana, "coins"))
        assertEquals(EstadoVenda.REMOVIDOS, diario.ultimos().single().estado)

        // reinicio: um servico novo com o mesmo diario recupera
        val relatorio = servico().recuperar()
        assertEquals(1, relatorio.size, relatorio.toString())
        assertEquals(40L, eco.saldo(ana, "coins"))
        assertEquals(EstadoVenda.PAGA, diario.ultimos().single().estado)
        // recuperar de novo nao paga outra vez
        servico().recuperar()
        assertEquals(40L, eco.saldo(ana, "coins"))
    }

    @Test fun recuperacaoNaoPagaDeNovoSeJaTinhaPagadoAntesDaQueda() {
        colheita.dar(ana, "wheat", 1, 4)
        // o deposito entrou na economia, mas o servidor caiu antes de gravar PAGA: simulamos deixando o diario em REMOVIDOS
        val sv = servico()
        assertTrue(sv.vender(pedido(1, trigo(1, 2, 20))).get().ok)
        val pago = diario.ultimos().single()
        diario.linhas += pago.copy(estado = EstadoVenda.REMOVIDOS)
        servico().recuperar()
        assertEquals(40L, eco.saldo(ana, "coins"), "a chave de idempotencia evita o pagamento duplo")
        assertEquals(EstadoVenda.PAGA, diario.ultimos().single().estado)
    }

    @Test fun quedaDuranteARemocaoVaiParaRevisaoENaoPagaNada() {
        colheita.dar(ana, "wheat", 1, 4)
        diario.gravar(TxVenda("t9", EstadoVenda.REMOVENDO, 0, ana.toString(), "Ana", "coins", 40, listOf(trigo(1, 2, 20))))
        servico().recuperar()
        assertEquals(EstadoVenda.PENDENTE_REVISAO, diario.ultimos().single().estado)
        assertEquals(0L, eco.saldo(ana, "coins"))
        assertTrue(avisos.isNotEmpty(), "admin avisado")
    }

    @Test fun reservadaSemRemocaoViraRecusada() {
        diario.gravar(TxVenda("t8", EstadoVenda.RESERVADA, 0, ana.toString(), "Ana", "coins", 40, listOf(trigo(1, 2, 20))))
        servico().recuperar()
        assertEquals(EstadoVenda.RECUSADA, diario.ultimos().single().estado)
    }

    @Test fun mutacaoSeparaAPilhaEMudaOPreco() {
        colheita.dar(ana, "wheat", 1, 3); colheita.dar(ana, "wheat", 1, 2, "golden")
        val r = servico().vender(pedido(1, trigo(1, 2, 40).copy(mut = "golden"))).get()
        assertTrue(r.ok, r.mensagem); assertEquals(80L, r.total)
        assertEquals(3L, colheita.total(ana, "wheat", 1), "a pilha sem mutacao nao foi tocada")
        assertEquals(0L, colheita.total(ana, "wheat", 1, "golden"))
    }

    @Test fun naoVendeMutacaoQueNaoTem() {
        colheita.dar(ana, "wheat", 1, 3)
        assertEquals(MotivoVenda.SEM_ITEM, servico().vender(pedido(1, trigo(1, 1, 20).copy(mut = "golden"))).get().motivo)
    }

    @Test fun textoDeMutacaoForjadoERecusado() {
        colheita.dar(ana, "wheat", 1, 3)
        assertEquals(MotivoVenda.PEDIDO_INVALIDO, servico().vender(pedido(1, trigo(1, 1, 20).copy(mut = "Golden;DROP"))).get().motivo)
    }

    @Test fun diarioGravaAntesDeAgir() {
        colheita.dar(ana, "wheat", 1, 1)
        servico().vender(pedido(1, trigo(1, 1, 20))).get()
        assertEquals(listOf(EstadoVenda.RESERVADA, EstadoVenda.REMOVENDO, EstadoVenda.REMOVIDOS, EstadoVenda.PAGA), diario.linhas.map { it.estado })
    }
}
