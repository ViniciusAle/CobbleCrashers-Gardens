package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BuffsTest {
    private val n = Niveis.padrao()   // limite 5 x nivel; 2 estrelas 10% + 1% por nivel; 3 estrelas 2% + 0,5% por nivel

    @Test fun mostraLimiteEChancesDoNivelAtual() {
        val l = Buffs.linhas(3, n)
        assertEquals("Buffs do nível 3", l[0])
        assertEquals("Limite de plantas: 15", l[1])
        assertEquals("Estrelas: 1★ 83,5% · 2★ 13% · 3★ 3,5%", l[2])
    }

    @Test fun tabelaComecaNoNivelAtualEMostraOsProximos() {
        val l = Buffs.linhas(3, n)
        assertTrue(l[3].startsWith("Próximos níveis"))
        assertEquals("Nv 3 (você): 15 plantas · 2★ 13% · 3★ 3,5%", l[4])
        assertEquals("Nv 4: 20 plantas · 2★ 14% · 3★ 4%", l[5])
        assertEquals(8, l.size)
    }

    @Test fun noUltimoNivelNaoHaProximos() {
        val l = Buffs.linhas(20, n)
        assertEquals("Buffs do nível 20", l[0]); assertTrue(l.any { it.contains("máximo") }); assertTrue(l.none { it.startsWith("Nv 21") })
    }

    @Test fun nivelForaDaTabelaUsaAsBordas() {
        assertEquals("Limite de plantas: 5", Buffs.linhas(0, n)[1].let { it.replace("5 ", "5 ") }.takeIf { it.startsWith("Limite") } ?: "")
    }

    @Test fun nenhumaLinhaPassaDoLimiteDoProtocolo() {
        for (nv in 1..20) { val l = Buffs.linhas(nv, n); assertTrue(l.size <= 12 && l.all { it.length <= 100 }, "nivel $nv") }
    }
}
