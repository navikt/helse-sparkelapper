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

/**
 * Konsumerer bare mens [erÅpent] er sann. Hver gang vinduet åpner, lages en ny konsument med [lagKonsument],
 * fordi en `RecordConsumer` ikke kan startes på nytt etter at `run()` har returnert.
 *
 * Feiler konsumenten, stoppes rapiden. Når rapiden stopper, stoppes konsumenten i `onShutdown`.
 */
internal class Kveldskonsument(
    private val erÅpent: () -> Boolean,
    private val lagKonsument: () -> Konsument,
    private val sjekkHvert: Duration = Duration.ofSeconds(30),
) : RapidsConnection.StatusListener {
    private val startet = AtomicBoolean(false)
    private val avslutter = CountDownLatch(1)

    @Volatile
    private var kontrolltråd: Thread? = null

    override fun onReady(rapidsConnection: RapidsConnection) {
        if (!startet.compareAndSet(false, true)) return
        kontrolltråd = thread(name = "oppgave-endret-vindu") { følgVinduet(rapidsConnection) }
    }

    override fun onShutdown(rapidsConnection: RapidsConnection) {
        avslutter.countDown()
        kontrolltråd?.join()
    }

    private fun følgVinduet(rapidsConnection: RapidsConnection) {
        var aktiv: AktivKonsument? = null
        do {
            val åpent = erÅpent()
            if (åpent && aktiv == null) {
                loggInfo("Vinduet har åpnet. Starter konsumering av oppgavehendelser")
                aktiv = AktivKonsument(lagKonsument(), rapidsConnection)
            } else if (!åpent && aktiv != null) {
                aktiv.stopp()
                aktiv = null
                loggInfo("Vinduet har lukket. Stoppet konsumering av oppgavehendelser")
            }
        } while (!avslutter.await(sjekkHvert.toMillis(), TimeUnit.MILLISECONDS))
        aktiv?.stopp()
    }

    private class AktivKonsument(
        private val consumer: Konsument,
        rapidsConnection: RapidsConnection,
    ) {
        private val tråd =
            thread(name = "record-consumer-oppgave-endret") {
                try {
                    consumer.run()
                } catch (err: Throwable) {
                    loggError("Konsumeringen av oppgavehendelser feilet. Stopper rapiden, slik at poden starter på nytt", err)
                    rapidsConnection.stop()
                }
            }

        fun stopp() {
            consumer.stop()
            tråd.join()
        }
    }
}
