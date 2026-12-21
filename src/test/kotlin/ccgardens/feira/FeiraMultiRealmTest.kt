package ccgardens.feira

import ccecon.api.Autor
import ccecon.api.Contexto
import ccecon.api.Economia
import ccecon.api.EconomiaFalsa
import ccecon.api.Moeda
import ccecon.api.Resultado
import ccecon.api.TipoErro
import java.util.UUID
import java.util.concurrent.CompletableFuture
import java.util.concurrent.Executor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeiraMultiRealmTest {
    private val ana = UUID(0, 1)
    private val eco = EconomiaFalsa().also { it.registrarMoeda(Moeda("coins", "Coins", "C", 0)) }
    private val cfg = ConfigFeira(10 * 60_000L, 1, listOf(ItemFeira("wheat", 1, 10, 3, 3, 2)))
    private val avisos = ArrayList<String>()

    private class Inv : PortaEntrega {
        var total = 0
        override fun cabe(jogador: UUID, crop: String, qtd: Int) = true
        override fun entregar(jogador: UUID, crop: String, qtd: Int): Boolean { total += qtd; return true }
    }

    private fun servico(e: Economia, est: EstadoFeira, inv: Inv, realm: String) =
        ServicoFeira(e, "coins", { cfg }, { 1L }, { 5 * 60_000L }, est, inv, {}, { avisos += it }, Executor { it.run() }, { realm })

    private fun dar(v: Long) { eco.depositar(ana, "coins", v, Contexto("teste", "setup", "setup:$v", Autor.MOD)).get() }

    @Test fun doisRealmsComOMesmoContadorNaoUsamAMesmaChave() {
        dar(100)
        // cada instancia tem o proprio EstadoFeira (contador de pedidos igual), mas a economia e uma so
        val a = servico(eco, EstadoFeira(), Inv(), "survival-1")
        val b = servico(eco, EstadoFeira(), Inv(), "survival-2")
        assertTrue(a.comprar(ana, "wheat", 1).get().ok)
        assertTrue(b.comprar(ana, "wheat", 1).get().ok)
        assertEquals(80L, eco.saldo(ana, "coins"), "as duas compras foram cobradas")
    }

    @Test fun ecoIndisponivelNaoSoltaAReservaNemEntrega() {
        dar(100)
        val fora = object : Economia by eco {
            override fun retirar(jogador: UUID, moeda: String, valor: Long, ctx: Contexto): CompletableFuture<Resultado> =
                CompletableFuture.completedFuture(Resultado.Erro(TipoErro.INDISPONIVEL, "banco fora"))
        }
        val est = EstadoFeira(); val inv = Inv()
        val r = servico(fora, est, inv, "survival-1").comprar(ana, "wheat", 1).get()
        assertFalse(r.ok)
        assertEquals(1, est.pedidos.size, "o pedido continua RESERVADO para reconciliar com a mesma chave")
        assertEquals(0, inv.total)
        // o Eco volta: a recuperacao cobra uma vez e entrega
        servico(eco, est, inv, "survival-1").recuperar()
        assertEquals(90L, eco.saldo(ana, "coins")); assertEquals(1, inv.total); assertTrue(est.pedidos.isEmpty())
    }
}
