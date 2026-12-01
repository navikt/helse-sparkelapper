package no.nav.helse.sparkel.skjermetendret

import org.apache.kafka.clients.consumer.ConsumerRecord
import org.slf4j.LoggerFactory

internal class SkjermetEndretHåndterer(
    private val skjermetEndretPubliserer: SkjermetEndretPubliserer,
) {
    private val sikkerlogg = LoggerFactory.getLogger("tjenestekall")

    fun håndter(record: ConsumerRecord<String, String>) {
        val fnr = record.key()
        val maskedFnr = fnr.first() + "#".repeat(9) + fnr.last()
        val skjermet = record.value().toBoolean()

        sikkerlogg.info("Leste inn melding for skjermet-status for $maskedFnr: Skjermet=$skjermet")
        skjermetEndretPubliserer.publiserSkjermetEndring(fnr, skjermet)
    }
}
