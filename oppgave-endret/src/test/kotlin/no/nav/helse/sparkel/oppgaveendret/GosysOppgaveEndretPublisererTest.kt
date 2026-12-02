package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import no.nav.sykepenger.libs.testing.testdata.lagIdentitetsnummer
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

class GosysOppgaveEndretPublisererTest {
    private val fødselsnummer = lagIdentitetsnummer()
    private val identitetsnummer = Identitetsnummer.fraString(fødselsnummer)

    @Test
    fun `publiserer gosys_oppgave_endret med fødselsnummeret som nøkkel`() {
        val testRapid = TestRapid()

        GosysOppgaveEndretPubliserer(testRapid).publiser(identitetsnummer)

        assertEquals(1, testRapid.inspektør.size)
        assertEquals(fødselsnummer, testRapid.inspektør.key(0))
        val melding = testRapid.inspektør.message(0)
        assertEquals("gosys_oppgave_endret", melding["@event_name"].asString())
        assertEquals(fødselsnummer, melding["fødselsnummer"].asString())
        assertDoesNotThrow { UUID.fromString(melding["@id"].asString()) }
        assertDoesNotThrow { LocalDateTime.parse(melding["@opprettet"].asString()) }
    }

    @Test
    fun `venter 20 ms etter hver sending, så Spesialist får andre meldinger innimellom`() {
        val publiserer = GosysOppgaveEndretPubliserer(TestRapid())

        val start = System.nanoTime()
        publiserer.publiser(identitetsnummer)
        publiserer.publiser(identitetsnummer)

        assertTrue(Duration.ofNanos(System.nanoTime() - start) >= Duration.ofMillis(40))
    }

    @Test
    fun `kaster når sendingen feiler`() {
        assertThrows<IllegalStateException> { GosysOppgaveEndretPubliserer(FeilendeRapid()).publiser(identitetsnummer) }
    }
}
