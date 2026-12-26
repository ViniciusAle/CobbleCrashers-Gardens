package ccgardens.api

import kotlin.test.Test
import kotlin.test.assertEquals

class EventosJardimTest {
    @Test fun semJardimNaoHaEvento() = assertEquals(emptySet(), EventosJardim.ativos())

    @Test fun devolveOQueAFonteDiz() {
        val antes = EventosJardim.fonte
        try {
            EventosJardim.fonte = { setOf("rain") }
            assertEquals(setOf("rain"), EventosJardim.ativos())
        } finally { EventosJardim.fonte = antes }
    }
}
