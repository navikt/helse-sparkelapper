package no.nav.helse.sparkel.skjermetendret

import no.nav.sykepenger.libs.logging.loggError
import org.apache.kafka.clients.consumer.ConsumerRecord

internal class SkjermetEndretHåndterer(
    private val skjermetEndretPubliserer: SkjermetEndretPubliserer,
) {
    fun håndter(record: ConsumerRecord<String, String>) {
        val nøkkel: String? = record.key()
        val identitetsnummer =
            nøkkel?.let { runCatching { Identitetsnummer.fraString(it) }.getOrNull() }
                ?: return loggError(
                    "Hopper over skjermet-melding fordi nøkkelen ikke er et gyldig identitetsnummer",
                    "nøkkel" to nøkkel,
                    "offset" to record.offset().toString(),
                )
        val skjermet = record.value().toBoolean()
        skjermetEndretPubliserer.publiserSkjermetEndring(identitetsnummer, skjermet)
    }
}
