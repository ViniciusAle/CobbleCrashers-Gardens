package ccgardens.nucleo

import kotlin.test.Test
import kotlin.test.assertEquals

class PrecoTest {
    private val r = RegrasPreco()

    @Test fun estrelasMultiplicamOPrecoBase() {
        assertEquals(100L, Preco.calcular(100, 1, emptyList(), r))
        assertEquals(150L, Preco.calcular(100, 2, emptyList(), r))
        assertEquals(250L, Preco.calcular(100, 3, emptyList(), r))
    }

    @Test fun mutacoesMultiplicamTudo() {
        assertEquals(300L, Preco.calcular(100, 1, listOf(1.5, 2.0), r))
        assertEquals(750L, Preco.calcular(100, 3, listOf(1.5, 2.0), r))
    }

    @Test fun arredondaParaBaixo() {
        assertEquals(22L, Preco.calcular(15, 2, emptyList(), r))   // 22,5
        assertEquals(1L, Preco.calcular(1, 2, emptyList(), r))     // 1,5
        assertEquals(0L, Preco.calcular(0, 3, listOf(5.0), r))
    }

    @Test fun tetoLimitaOMultiplicadorTotal() {
        // 2,5 x 10 x 10 = 250 > 50: vale 50 x base
        assertEquals(5_000L, Preco.calcular(100, 3, listOf(10.0, 10.0), r))
        assertEquals(5_000L, Preco.calcular(100, 3, listOf(10.0, 10.0), r.copy(tetoMultiplicador = 50.0)))
    }

    @Test fun tetoZeroTiraOLimite() {
        assertEquals(25_000L, Preco.calcular(100, 3, listOf(10.0, 10.0), r.copy(tetoMultiplicador = 0.0)))
    }

    @Test fun estrelasForaDaFaixaViramUmaOuTres() {
        assertEquals(100L, Preco.calcular(100, 0, emptyList(), r))
        assertEquals(250L, Preco.calcular(100, 9, emptyList(), r))
    }

    @Test fun nuncaPassaDoLimiteDoLong() {
        assertEquals(Long.MAX_VALUE, Preco.calcular(Long.MAX_VALUE, 3, listOf(1000.0), r.copy(tetoMultiplicador = 0.0)))
    }
}
