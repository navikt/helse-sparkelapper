package no.nav.helse.sparkel.skjermetendret

import com.github.navikt.tbd_libs.rapids_and_rivers.asLocalDateTime
import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import no.nav.sykepenger.libs.testing.testdata.lagIdentitetsnummer
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.LocalDateTime
import java.util.UUID

class SkjermetEndretHåndtererTest {
    private val testRapid = TestRapid()
    private val håndterer = SkjermetEndretHåndterer(SkjermetEndretPubliserer(testRapid))
    private val fødselsnummer = lagIdentitetsnummer()

    @Test
    fun `publiserer endret_skjermetinfo når personen blir skjermet`() {
        val førHåndtering = LocalDateTime.now()

        håndterer.håndter(lagRecord(fødselsnummer, "true"))

        assertEquals(1, testRapid.inspektør.size)
        assertEquals(fødselsnummer, testRapid.inspektør.key(0))
        val melding = testRapid.inspektør.message(0)
        assertEquals("endret_skjermetinfo", melding["@event_name"].asString())
        assertEquals(fødselsnummer, melding["fødselsnummer"].asString())
        assertEquals(true, melding["skjermet"].asBoolean())
        assertDoesNotThrow { UUID.fromString(melding["@id"].asString()) }
        val opprettet = melding["@opprettet"].asLocalDateTime()
        assertTrue(!opprettet.isBefore(førHåndtering) && !opprettet.isAfter(LocalDateTime.now()))
    }

    @Test
    fun `publiserer endret_skjermetinfo når skjermingen blir opphevet`() {
        håndterer.håndter(lagRecord(fødselsnummer, "false"))

        assertEquals(1, testRapid.inspektør.size)
        assertEquals(false, testRapid.inspektør.message(0)["skjermet"].asBoolean())
    }

    @Test
    fun `hopper over meldingen når nøkkelen ikke er et identitetsnummer`() {
        håndterer.håndter(lagRecord("1234", "true"))

        assertEquals(0, testRapid.inspektør.size)
    }

    private fun lagRecord(
        key: String,
        value: String,
    ) = ConsumerRecord(SKJERMET_TOPIC, 0, 0, key, value)
}
