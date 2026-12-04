package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import no.nav.sykepenger.libs.testing.testdata.lagIdentitetsnummer
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.apache.kafka.common.header.internals.RecordHeaders
import org.apache.kafka.common.record.TimestampType
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.Instant
import java.util.Optional

class OppgaveEndretHåndtererTest {
    private val testRapid = TestRapid()
    private val publisertTidspunkt = Instant.parse("2026-12-03T20:16:00Z")
    private val håndterer = OppgaveEndretHåndterer(GosysOppgaveEndretPubliserer(testRapid)) { publisertTidspunkt }
    private val fødselsnummer = lagIdentitetsnummer()

    @Test
    fun `publiserer gosys_oppgave_endret med en gang for en relevant oppgave`() {
        håndterer.håndter(lagRecord(lagOppgavehendelse(ident = fødselsnummer)))

        assertEquals(1, testRapid.inspektør.size)
        assertEquals(fødselsnummer, testRapid.inspektør.key(0))
    }

    @Test
    fun `sender bare én melding per person for endringer fra før forrige melding`() {
        håndterer.håndter(lagRecord(lagOppgavehendelse(ident = fødselsnummer), endret = publisertTidspunkt.minusSeconds(60)))
        håndterer.håndter(
            lagRecord(lagOppgavehendelse(ident = fødselsnummer, hendelsestype = "OPPGAVE_FERDIGSTILT"), endret = publisertTidspunkt),
        )

        assertEquals(1, testRapid.inspektør.size)
    }

    @Test
    fun `sender ny melding når oppgaven er endret etter forrige melding`() {
        håndterer.håndter(lagRecord(lagOppgavehendelse(ident = fødselsnummer), endret = publisertTidspunkt.minusSeconds(60)))
        håndterer.håndter(
            lagRecord(lagOppgavehendelse(ident = fødselsnummer, hendelsestype = "OPPGAVE_FERDIGSTILT"), endret = publisertTidspunkt.plusSeconds(1)),
        )

        assertEquals(2, testRapid.inspektør.size)
    }

    @Test
    fun `ignorerer OPPGAVE_ENDRET`() {
        håndterer.håndter(lagRecord(lagOppgavehendelse(hendelsestype = "OPPGAVE_ENDRET")))

        assertEquals(0, testRapid.inspektør.size)
    }

    @Test
    fun `ignorerer oppgave med annet tema enn SYK`() {
        håndterer.håndter(lagRecord(lagOppgavehendelse(tema = "DAG")))

        assertEquals(0, testRapid.inspektør.size)
    }

    @Test
    fun `ignorerer oppgave med annen identtype enn folkeregisterident`() {
        håndterer.håndter(lagRecord(lagOppgavehendelse(identType = "NPID")))

        assertEquals(0, testRapid.inspektør.size)
    }

    @Test
    fun `ignorerer oppgave uten bruker`() {
        håndterer.håndter(lagRecord("""{"hendelse":{"hendelsestype":"OPPGAVE_OPPRETTET"},"oppgave":{"oppgaveId":123}}"""))

        assertEquals(0, testRapid.inspektør.size)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1234567890", "123456789012", "1234567890a", ""])
    fun `hopper over oppgaven når identen ikke er et gyldig identitetsnummer`(ident: String) {
        håndterer.håndter(lagRecord(lagOppgavehendelse(ident = ident)))

        assertEquals(0, testRapid.inspektør.size)
    }

    @Test
    fun `kaster når meldingen ikke er gyldig JSON`() {
        assertThrows<Exception> { håndterer.håndter(lagRecord("ikke json")) }
    }

    @Test
    fun `kaster når sending feiler, og prøver igjen for samme person`() {
        val rapid = FeilendeRapid()
        val håndterer = OppgaveEndretHåndterer(GosysOppgaveEndretPubliserer(rapid))
        val record = lagRecord(lagOppgavehendelse(ident = fødselsnummer))

        assertThrows<Exception> { håndterer.håndter(record) }
        assertThrows<Exception> { håndterer.håndter(record) }
        assertEquals(2, rapid.forsøk)
    }

    private fun lagRecord(
        value: String,
        endret: Instant = publisertTidspunkt.minusSeconds(60),
    ) = ConsumerRecord(
        "oppgavehendelse",
        0,
        0,
        endret.toEpochMilli(),
        TimestampType.CREATE_TIME,
        0,
        value.length,
        "",
        value,
        RecordHeaders(),
        Optional.empty(),
    )

    @Language("JSON")
    private fun lagOppgavehendelse(
        ident: String = fødselsnummer,
        hendelsestype: String = "OPPGAVE_OPPRETTET",
        tema: String = "SYK",
        identType: String = "FOLKEREGISTERIDENT",
    ) = """
        {
            "hendelse": {
                "hendelsestype": "$hendelsestype"
            },
            "oppgave": {
                "oppgaveId": 123,
                "kategorisering": {
                    "tema": "$tema"
                },
                "bruker": {
                    "ident": "$ident",
                    "identType": "$identType"
                }
            }
        }
        """
}
