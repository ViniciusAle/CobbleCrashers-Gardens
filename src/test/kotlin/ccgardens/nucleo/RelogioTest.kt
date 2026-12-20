package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals

class RelogioTest {
    private var sistema = 1_000_000L
    private fun relogio(desligado: Long = 0, visto: Long = 0) = Relogio({ sistema }, desligado, visto)

    @Test fun tempoDeJardimEhOSistemaMenosODesligado() {
        assertEquals(1_000_000L, relogio().agora())
        assertEquals(990_000L, relogio(desligado = 10_000).agora())
    }

    @Test fun servidorDesligadoNaoContaNoTempoDeJardim() {
        // o servidor foi visto vivo a 1_000_000; ficou fora 50_000 ms e voltou
        val r = relogio(visto = 1_000_000L)
        val antes = r.agora()
        sistema += 50_000
        r.aoIniciarServidor()
        assertEquals(antes, r.agora(), "o tempo de jardim nao andou durante o desligamento")
        assertEquals(50_000L, r.desligadoAcumulado)
        sistema += 10_000
        assertEquals(antes + 10_000, r.agora())
    }

    @Test fun relogioDoSistemaQueVoltaNaoCriaTempoNegativo() {
        val r = relogio(visto = 2_000_000L) // visto "no futuro": relogio do sistema voltou
        r.aoIniciarServidor()
        assertEquals(0L, r.desligadoAcumulado)
    }

    @Test fun descontarDesligadoPodeSerDesligado() {
        val r = Relogio({ sistema }, 0, 1_000_000L, descontarDesligado = false)
        sistema += 50_000
        r.aoIniciarServidor()
        assertEquals(0L, r.desligadoAcumulado)
        assertEquals(sistema, r.agora())
    }

    @Test fun batidaGuardaOUltimoMomentoVisto() {
        val r = relogio()
        sistema += 5
        r.batida()
        assertEquals(sistema, r.visto)
    }
}
