package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ImpulsoTest {
    private val min = 60_000L

    @Test fun semImpulsoOFatorEUm() = assertEquals(1.0, ImpulsoChance().fator(0))

    @Test fun valeAteOFimDaDuracao() {
        val i = ImpulsoChance(); i.definir(5.0, 10 * min, agora = 1000)
        assertEquals(5.0, i.fator(1000 + 10 * min - 1))
        assertEquals(1.0, i.fator(1000 + 10 * min))
        assertFalse(i.ativo(1000 + 10 * min))
    }

    @Test fun semDuracaoValeAteSerLimpo() {
        val i = ImpulsoChance(); i.definir(3.0, null, agora = 0)
        assertEquals(3.0, i.fator(Long.MAX_VALUE / 2))
        i.limpar(); assertEquals(1.0, i.fator(5))
    }

    @Test fun restanteMostraOQueFalta() {
        val i = ImpulsoChance(); i.definir(2.0, 5 * min, agora = 0)
        assertEquals(3 * min, i.restanteMs(2 * min)); assertNull(ImpulsoChance().restanteMs(0))
        val sem = ImpulsoChance(); sem.definir(2.0, null, 0); assertNull(sem.restanteMs(100))
    }

    @Test fun multiplicadorInvalidoELimitado() {
        val i = ImpulsoChance()
        i.definir(0.0, null, 0); assertEquals(1.0, i.fator(0), "0 ou negativo nao zera as chances")
        i.definir(1_000_000.0, null, 0); assertEquals(ImpulsoChance.MAXIMO, i.fator(0))
        assertTrue(ImpulsoChance.MAXIMO >= 100.0)
    }
}
