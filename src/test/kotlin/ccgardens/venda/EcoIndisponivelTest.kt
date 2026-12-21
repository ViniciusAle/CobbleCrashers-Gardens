package ccgardens.venda

import ccecon.api.Contexto
import ccecon.api.Economia
import ccecon.api.EconomiaFalsa
import ccecon.api.Moeda
import ccecon.api.Resultado
import ccecon.api.TipoErro
import java.util.UUID
import java.util.concurrent.CompletableFuture
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

/** Eco 0.4: o banco da rede pode estar fora e responde `INDISPONIVEL` (a operacao PODE ter sido aplicada). */
class EcoIndisponivel(private val real: Economia) : Economia by real {
    var fora = true
    override fun depositar(jogador: UUID, moeda: String, valor: Long, ctx: Contexto): CompletableFuture<Resultado> =
        if (fora) CompletableFuture.completedFuture(Resultado.Erro(TipoErro.INDISPONIVEL, "banco fora")) else real.depositar(jogador, moeda, valor, ctx)
    override fun retirar(jogador: UUID, moeda: String, valor: Long, ctx: Contexto): CompletableFuture<Resultado> =
        if (fora) CompletableFuture.completedFuture(Resultado.Erro(TipoErro.INDISPONIVEL, "banco fora")) else real.retirar(jogador, moeda, valor, ctx)
}

class VendaEcoIndisponivelTest {
    private val ana = UUID(0, 1)
    private val eco = EconomiaFalsa().also { it.registrarMoeda(Moeda("coins", "Coins", "C", 0)) }
    private val colheita = ColheitaFalsa()
    private val diario = DiarioMemoria()
    private val avisos = ArrayList<String>()
    private fun servico(e: Economia) =
        ServicoVenda(e, colheita, { 20L }, "coins", { 1_000L }, diario, { avisos += it }, Runnable::run, { "tx1" })

    @Test fun ecoIndisponivelNaoDevolveOsItensEFicaParaRecuperar() {
        colheita.dar(ana, "wheat", 1, 4)
        val fora = EcoIndisponivel(eco)
        val r = servico(fora).vender(PedidoVenda(ana, "Ana", 1, listOf(ItemVenda("wheat", 1, 2, 20)))).get()
        assertFalse(r.ok)
        assertEquals(2L, colheita.total(ana, "wheat", 1), "itens NAO voltam: o deposito pode ter entrado")
        assertEquals(EstadoVenda.REMOVIDOS, diario.ultimos().single().estado)
        assertEquals(1, avisos.size)
        // recuperar com o banco ainda fora nao muda nada
        servico(fora).recuperar()
        assertEquals(EstadoVenda.REMOVIDOS, diario.ultimos().single().estado)
        // banco volta: paga uma vez, com a mesma chave
        fora.fora = false
        servico(fora).recuperar(); servico(fora).recuperar()
        assertEquals(40L, eco.saldo(ana, "coins"))
        assertEquals(EstadoVenda.PAGA, diario.ultimos().single().estado)
    }
}
