package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals

class RegadoresTest {
    @Test fun unicaSoAClicada() = assertEquals(listOf(0 to 0), Regadores.deslocamentos(AreaRega.UM, 1, 0))

    @Test fun duasSaoAClicadaEAProximaNaDirecaoDoOlhar() {
        assertEquals(listOf(0 to 0, 1 to 0), Regadores.deslocamentos(AreaRega.DOIS, 1, 0))
        assertEquals(listOf(0 to 0, 0 to -1), Regadores.deslocamentos(AreaRega.DOIS, 0, -1))
    }

    @Test fun tresEmLinhaSaoAClicadaEUmaDeCadaLado() {
        assertEquals(listOf(0 to 0, 0 to 1, 0 to -1), Regadores.deslocamentos(AreaRega.TRES_LINHA, 1, 0))
        assertEquals(listOf(0 to 0, -1 to 0, 1 to 0), Regadores.deslocamentos(AreaRega.TRES_LINHA, 0, 1))
    }

    @Test fun tresPorTresCentradaComAClicadaPrimeiro() {
        val d = Regadores.deslocamentos(AreaRega.TRES_X_TRES, 0, 1)
        assertEquals(9, d.size); assertEquals(9, d.toSet().size); assertEquals(0 to 0, d[0])
        assertEquals(setOf(-1, 0, 1), d.map { it.first }.toSet())
    }

    @Test fun padroesDosTiers() {
        val p = Regadores.padroes()
        assertEquals(listOf("brass", "iron", "gold", "diamond"), p.keys.toList())
        assertEquals(listOf(20, 40, 70, 120), p.values.map { it.capacidade })
        assertEquals(listOf(AreaRega.UM, AreaRega.DOIS, AreaRega.TRES_LINHA, AreaRega.TRES_X_TRES), p.values.map { it.area })
    }

    @Test fun areaPeloTexto() {
        assertEquals(AreaRega.TRES_X_TRES, AreaRega.deTexto("3x3")); assertEquals(null, AreaRega.deTexto("4x4"))
    }
}
