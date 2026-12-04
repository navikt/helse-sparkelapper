package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import no.nav.sykepenger.libs.logging.loggError
import no.nav.sykepenger.libs.logging.loggInfo
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

internal interface Konsument {
    fun run()

    fun stop()
}

internal class Kveldskonsument(
    private val erÅpent: () -> Boolean,
    // En RecordConsumer kan ikke startes på nytt etter at run() har returnert, så hvert vindu trenger en ny.
    private val lagKonsument: () -> Konsument,
    private val sjekkHvert: Duration = Duration.ofSeconds(30),
) : RapidsConnection.StatusListener {
    private val startet = AtomicBoolean(false)
    private val avslutter = CountDownLatch(1)

    @Volatile
    private var feilet = false

    @Volatile
    private var kontrolltråd: Thread? = null

    override fun onReady(rapidsConnection: RapidsConnection) {
        if (!startet.compareAndSet(false, true)) return
        kontrolltråd = thread(name = "oppgave-endret-vindu") { følgVinduet(rapidsConnection) }
    }

    override fun onShutdown(rapidsConnection: RapidsConnection) {
        avslutter.countDown()
        kontrolltråd?.takeIf { it != Thread.currentThread() }?.join()
    }

    private fun følgVinduet(rapidsConnection: RapidsConnection) {
        var aktiv: AktivKonsument? = null
        do {
            val åpent = erÅpent()
            if (åpent && aktiv == null) {
                loggInfo("Vinduet har åpnet. Starter konsumering av oppgavehendelser")
                aktiv = startKonsument() ?: break
            } else if (!åpent && aktiv != null) {
                aktiv.stopp()
                aktiv = null
                loggInfo("Vinduet har lukket. Stoppet konsumering av oppgavehendelser")
            }
        } while (!avslutter.await(sjekkHvert.toMillis(), TimeUnit.MILLISECONDS))
        aktiv?.stopp()
        if (feilet) {
            loggError("Stopper rapiden, slik at poden starter på nytt")
            rapidsConnection.stop()
        }
    }

    private fun startKonsument(): AktivKonsument? =
        try {
            AktivKonsument(lagKonsument()) { err -> feil("Konsumeringen av oppgavehendelser feilet", err) }
        } catch (err: Throwable) {
            feil("Klarte ikke å lage konsumenten for oppgavehendelser", err)
            null
        }

    private fun feil(
        melding: String,
        err: Throwable,
    ) {
        loggError(melding, err)
        feilet = true
        avslutter.countDown()
    }

    private class AktivKonsument(
        private val consumer: Konsument,
        vedFeil: (Throwable) -> Unit,
    ) {
        private val tråd =
            thread(name = "record-consumer-oppgave-endret") {
                try {
                    consumer.run()
                } catch (err: Throwable) {
                    vedFeil(err)
                }
            }

        fun stopp() {
            consumer.stop()
            tråd.join()
        }
    }
}
