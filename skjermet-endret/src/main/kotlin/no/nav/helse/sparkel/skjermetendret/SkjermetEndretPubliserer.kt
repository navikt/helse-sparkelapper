package no.nav.helse.sparkel.skjermetendret

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import no.nav.sykepenger.libs.logging.loggInfo
import java.time.LocalDateTime
import java.util.UUID

internal class SkjermetEndretPubliserer(
    private val rapidConnection: RapidsConnection,
) {
    fun publiserSkjermetEndring(
        identitetsnummer: Identitetsnummer,
        skjermet: Boolean,
    ) {
        loggInfo("Publiserer endring på skjermet-status", "fødselsnummer" to identitetsnummer.verdi)

        val packet: JsonMessage =
            JsonMessage.newMessage(
                mapOf(
                    "@event_name" to "endret_skjermetinfo",
                    "@id" to UUID.randomUUID(),
                    "@opprettet" to LocalDateTime.now(),
                    "fødselsnummer" to identitetsnummer.verdi,
                    "skjermet" to skjermet,
                ),
            )
        rapidConnection.publish(identitetsnummer.verdi, packet.toJson())
    }
}
