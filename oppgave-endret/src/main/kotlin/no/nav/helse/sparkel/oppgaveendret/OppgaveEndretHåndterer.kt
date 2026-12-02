package no.nav.helse.sparkel.oppgaveendret

import no.nav.helse.sparkel.oppgaveendret.oppgave.Oppgave
import org.apache.kafka.clients.consumer.ConsumerRecord
import java.time.Instant

internal class OppgaveEndretHåndterer(
    private val publiserer: GosysOppgaveEndretPubliserer,
    private val nå: () -> Instant = Instant::now,
) {
    private val sistPublisert = mutableMapOf<String, Instant>()

    fun håndter(record: ConsumerRecord<String, String>) {
        val json = objectMapper.readTree(record.value())
        if (!Hendelse.fromJson(json).erRelevant()) return
        val oppgave = Oppgave.fromJson(json) ?: return
        if (!oppgave.erRelevant()) return
        // Spesialist sjekker Gosys når den får meldingen, så bare endringer etter forrige melding er nye for den.
        val endret = Instant.ofEpochMilli(record.timestamp())
        if (sistPublisert[oppgave.ident]?.let { endret <= it } == true) return
        val publisert = nå()
        publiserer.publiser(oppgave.ident)
        sistPublisert[oppgave.ident] = publisert
    }
}
