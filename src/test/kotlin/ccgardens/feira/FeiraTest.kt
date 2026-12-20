package ccgardens.feira

import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeiraTest {
    private val pool = listOf(
        ItemFeira("wheat", 40, 10, 5, 9, 3), ItemFeira("rye", 30, 15, 2, 2, 1), ItemFeira("carrot", 20, 25, 1, 4, 2),
        ItemFeira("potato", 10, 80, 1, 1, 1), ItemFeira("zero", 0, 5, 1, 1, 1),
    )
    private val cfg = ConfigFeira(10 * 60_000L, 3, pool)

    @Test fun mesmoPeriodoEMesmaSementeDaAsMesmasOfertas() {
        assertEquals(SorteioFeira.ofertas(7, 123, cfg), SorteioFeira.ofertas(7, 123, cfg))
    }

    @Test fun periodosDiferentesPodemDarOfertasDiferentes() {
        val varias = (0L..30L).map { SorteioFeira.ofertas(it, 123, cfg).map { o -> o.crop } }.toSet()
        assertTrue(varias.size > 3, "o sorteio varia de periodo para periodo")
    }

    @Test fun respeitaVagasSemRepetirEIgnoraPesoZero() {
        for (p in 0L..50L) {
            val o = SorteioFeira.ofertas(p, 9, cfg)
            assertEquals(3, o.size); assertEquals(3, o.map { it.crop }.toSet().size); assertTrue(o.none { it.crop == "zero" })
        }
    }

    @Test fun vagasMaioresQueOPoolDaTudoQueTem() = assertEquals(4, SorteioFeira.ofertas(1, 1, cfg.copy(vagas = 10)).size)

    @Test fun estoqueFicaEntreMinimoEMaximoEOPrecoEACotaVemDoItem() {
        for (p in 0L..200L) for (o in SorteioFeira.ofertas(p, 5, cfg.copy(vagas = 4))) {
            val i = pool.first { it.crop == o.crop }
            assertTrue(o.estoque in i.estoqueMin..i.estoqueMax, "$o"); assertEquals(i.preco, o.preco); assertEquals(i.cota, o.cota)
        }
    }

    @Test fun pesosMaioresSaemMaisVezes() {
        val c = ConfigFeira(60_000, 1, listOf(ItemFeira("wheat", 90, 1, 1, 1, 1), ItemFeira("potato", 10, 1, 1, 1, 1)))
        val cont = (0L..999L).groupingBy { SorteioFeira.ofertas(it, 77, c).first().crop }.eachCount()
        assertTrue((cont["wheat"] ?: 0) > 800 && (cont["potato"] ?: 0) in 40..200, cont.toString())
    }

    @Test fun periodoMudaACadaIntervaloDoRelogio() {
        val i = 10 * 60_000L
        assertEquals(0, SorteioFeira.periodo(0, i)); assertEquals(0, SorteioFeira.periodo(i - 1, i)); assertEquals(1, SorteioFeira.periodo(i, i))
    }

    @Test fun estadoReservaDevolveERenovaNoNovoPeriodo() {
        val a = UUID(0, 1); val e = EstadoFeira(); e.sincronizar(1)
        e.reservar(a, "wheat", 3)
        assertEquals(3, e.vendido("wheat")); assertEquals(3, e.comprado(a, "wheat"))
        e.devolver(a, "wheat", 5)   // nunca fica negativo
        assertEquals(0, e.vendido("wheat")); assertEquals(0, e.comprado(a, "wheat"))
        e.reservar(a, "rye", 1); assertTrue(e.sincronizar(2)); assertEquals(0, e.vendido("rye")); assertFalse(e.sincronizar(2))
    }
}
