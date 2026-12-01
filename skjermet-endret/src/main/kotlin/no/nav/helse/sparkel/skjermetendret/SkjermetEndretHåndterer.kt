package no.nav.helse.sparkel.skjermetendret

import org.apache.kafka.clients.consumer.ConsumerRecord

internal class SkjermetEndretHåndterer(
    private val skjermetEndretPubliserer: SkjermetEndretPubliserer,
) {
    fun håndter(record: ConsumerRecord<String, String>) {
        val fnr = record.key()
        val skjermet = record.value().toBoolean()
        skjermetEndretPubliserer.publiserSkjermetEndring(fnr, skjermet)
    }
}
