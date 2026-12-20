package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class IndexTest {
    private val ana = UUID(0, 1)
    private val crops = listOf("wheat", "carrot")
    private val muts = listOf("golden", "giant")   // 2 crops x (normal + 2) = 6 entradas

    @Test fun totalECadaCropVezesColunas() = assertEquals(6, Index.total(crops, muts))

    @Test fun colheitaSemMutacaoDescobreANormalEComMutacaoUmaPorMutacao() {
        val i = IndicesJardim()
        assertEquals(listOf("wheat|normal"), i.registrar(ana, "wheat", emptySet()))
        assertEquals(listOf("wheat|giant", "wheat|golden"), i.registrar(ana, "wheat", setOf("golden", "giant")))
        assertEquals(3, i.descobertas(ana).size)
    }

    @Test fun repetirNaoDescobreDeNovo() {
        val i = IndicesJardim(); i.registrar(ana, "wheat", setOf("golden"))
        assertTrue(i.registrar(ana, "wheat", setOf("golden")).isEmpty())
    }

    @Test fun percentualArredondaParaBaixoEChegaA100() {
        assertEquals(0, Index.percentual(emptySet(), crops, muts))
        assertEquals(16, Index.percentual(setOf("wheat|normal"), crops, muts))   // 1/6
        assertEquals(50, Index.percentual(setOf("wheat|normal", "wheat|golden", "wheat|giant"), crops, muts))
        val i = IndicesJardim(); i.descobrirTudo(ana, crops, muts)
        assertEquals(100, Index.percentual(i.descobertas(ana), crops, muts))
    }

    @Test fun entradasForaDaConfigNaoContam() {
        val d = setOf("wheat|normal", "banana|normal", "wheat|sumiu")
        assertEquals(1, Index.achadas(d, crops, muts))
        assertEquals(16, Index.percentual(d, crops, muts))
    }

    @Test fun semCropsOuSemEntradasOPercentualEZero() = assertEquals(0, Index.percentual(setOf("a|normal"), emptyList(), emptyList()))

    @Test fun estadoDoMarcoBloqueadoDisponivelOuResgatado() {
        val m = Marco(50, listOf(Recompensa.Coins(100)))
        assertEquals(Index.Estado.BLOQUEADO, Index.estado(49, m, emptySet()))
        assertEquals(Index.Estado.DISPONIVEL, Index.estado(50, m, emptySet()))
        assertEquals(Index.Estado.RESGATADO, Index.estado(100, m, setOf(50)))
    }

    @Test fun marcarResgatadoSoFuncionaUmaVez() {
        val i = IndicesJardim()
        assertTrue(i.marcarResgatado(ana, 25)); assertFalse(i.marcarResgatado(ana, 25))
        i.resetar(ana); assertTrue(i.resgatados(ana).isEmpty() && i.descobertas(ana).isEmpty())
    }

    @Test fun coinsDoMarcoSomaSoAsRecompensasDeCoins() =
        assertEquals(150L, Marco(25, listOf(Recompensa.Coins(100), Recompensa.Item("minecraft:apple", 2), Recompensa.Coins(50))).coins)
}
