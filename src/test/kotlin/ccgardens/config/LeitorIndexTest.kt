package ccgardens.config

import ccgardens.nucleo.Recompensa
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LeitorIndexTest {
    @Test fun oExemploEmbutidoEValidoComQuatroMarcosEmOrdem() {
        val r = LeitorIndex.ler(Exemplos.INDEX_JSON, "index.json")
        assertEquals(emptyList(), r.erros)
        assertEquals(listOf(25, 50, 75, 100), r.config!!.marcos.map { it.percentual })
        assertEquals(500L, r.config!!.marcos[0].coins)
        assertTrue(r.config!!.marcos[1].recompensas.any { it is Recompensa.Item && it.qtd == 2 })
        assertTrue(r.config!!.marcos[3].recompensas.any { it is Recompensa.Comando })
    }

    @Test fun marcoComPorcentagemOuRecompensaInvalidaDaErro() {
        val r = LeitorIndex.ler("""{"milestones": {"150": {"rewards": []}, "50": {"rewards": [{"type": "coins", "amount": 0}, {"type": "item", "id": "Diamante", "count": 99}, {"type": "magia"}]}}}""", "i.json")
        assertNull(r.config)
        assertEquals(4, r.erros.size, r.erros.toString())
    }

    @Test fun semMilestonesOuJsonRuimDaErro() {
        assertNull(LeitorIndex.ler("""{"discovery_xp": 5}""", "i.json").config)
        assertNull(LeitorIndex.ler("isto nao e json", "i.json").config)
    }
}
