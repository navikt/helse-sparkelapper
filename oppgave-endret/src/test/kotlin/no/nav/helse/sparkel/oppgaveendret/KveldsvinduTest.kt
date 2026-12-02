package no.nav.helse.sparkel.oppgaveendret

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalTime

class KveldsvinduTest {
    @Test
    fun `vinduet er åpent mellom 21_15 og 21_21`() {
        assertTrue(Kveldsvindu.erÅpent(LocalTime.of(21, 16)))
    }

    @Test
    fun `vinduet er lukket før 21_15 og etter 21_21`() {
        assertFalse(Kveldsvindu.erÅpent(LocalTime.of(21, 14)))
        assertFalse(Kveldsvindu.erÅpent(LocalTime.of(21, 22)))
    }
}
