package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.OutgoingMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import no.nav.sykepenger.libs.logging.loggInfo
import java.time.Duration
import java.time.LocalDateTime
import java.util.UUID

internal class GosysOppgaveEndretPubliserer(
    private val rapidsConnection: RapidsConnection,
) {
    fun publiser(identitetsnummer: Identitetsnummer) {
        val fødselsnummer = identitetsnummer.verdi
        val id = UUID.randomUUID()
        val melding =
            JsonMessage.newMessage(
                mapOf(
                    "@event_name" to "gosys_oppgave_endret",
                    "@id" to id,
                    "@opprettet" to LocalDateTime.now(),
                    "fødselsnummer" to fødselsnummer,
                ),
            )
        val (_, feilet) = rapidsConnection.publish(listOf(OutgoingMessage(melding.toJson(), fødselsnummer)))
        feilet.firstOrNull()?.let { throw IllegalStateException("Klarte ikke å publisere gosys_oppgave_endret", it.error) }
        loggInfo("Publiserte gosys_oppgave_endret", "@id" to id.toString(), "fødselsnummer" to fødselsnummer)
        Thread.sleep(PAUSE_ETTER_SENDING)
    }

    private companion object {
        // Uten pause havner tusenvis av meldinger på rapiden samtidig. Andre meldinger til Spesialist må da vente bak dem.
        private val PAUSE_ETTER_SENDING = Duration.ofMillis(20)
    }
}
