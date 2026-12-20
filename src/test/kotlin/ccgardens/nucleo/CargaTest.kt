package ccgardens.nucleo

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Rede de seguranca de desempenho da matematica pura: 2.000 plantas, a varredura de cada segundo e o catch-up de chunk velho. */
class CargaTest {
    private val regras = RegrasCrescimento(crescimentoMs = 600_000, exigeAgua = true)
    private val dono = UUID(0, 1)

    @Test fun duasMilPlantasAvancamEmMuitoMenosDeUmSegundo() {
        val agora = 10_000_000L
        val plantas = List(2000) { Planta("wheat", dono, 0, agora - 300_000 - it, crescimentoMs = it * 100L, aguaAte = agora + 600_000) }
        repeat(3) { plantas.forEach { Avanco.avancar(it, agora, regras) } }   // aquece a JVM
        val t0 = System.nanoTime()
        repeat(60) { s -> plantas.forEach { Avanco.avancar(it, agora + s * 1000L, regras); Avanco.proximaTransicaoMs(it, regras, agora); Hidratacao.nivel(it.aguaAte, agora, regras.duracaoAguaMs) } }
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertTrue(ms < 2000, "60 varreduras de 2.000 plantas levaram $ms ms")
    }

    @Test fun catchUpDeChunkVelhoTemTetoDeSeteDias() {
        val p = Planta("wheat", dono, 0, 0, aguaAte = Long.MAX_VALUE / 2)
        val depois = Avanco.avancar(p, 365L * 24 * 3600 * 1000, regras.copy(crescimentoMs = Long.MAX_VALUE / 4))
        assertEquals(RegrasCrescimento.SETE_DIAS_MS, depois.crescimentoMs, "um ano parado conta so 7 dias")
    }
}
