package no.nav.helse.sparkel.oppgaveendret

import no.nav.helse.sparkel.oppgaveendret.oppgave.Oppgave
import no.nav.sykepenger.libs.logging.loggError
import org.apache.kafka.clients.consumer.ConsumerRecord
import java.time.Instant

internal class OppgaveEndretHåndterer(
    private val publiserer: GosysOppgaveEndretPubliserer,
    private val nå: () -> Instant = Instant::now,
) {
    private val sistPublisert = mutableMapOf<Identitetsnummer, Instant>()

    fun håndter(record: ConsumerRecord<String, String>) {
        val json = objectMapper.readTree(record.value())
        if (!Hendelse.fromJson(json).erRelevant()) return
        val oppgave = Oppgave.fromJson(json) ?: return
        if (!oppgave.erRelevant()) return
        val identitetsnummer =
            runCatching { Identitetsnummer.fraString(oppgave.ident) }.getOrNull()
                ?: return loggError(
                    "Hopper over oppgavehendelse fordi identen ikke er et gyldig identitetsnummer",
                    "ident" to oppgave.ident,
                    "oppgaveId" to oppgave.id.toString(),
                    "offset" to record.offset().toString(),
                )
        // Spesialist sjekker Gosys når den får meldingen, så bare endringer etter forrige melding er nye for den.
        val endret = Instant.ofEpochMilli(record.timestamp())
        if (sistPublisert[identitetsnummer]?.let { endret <= it } == true) return
        val publisert = nå()
        publiserer.publiser(identitetsnummer)
        sistPublisert[identitetsnummer] = publisert
    }
}
