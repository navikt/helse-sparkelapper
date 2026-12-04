package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.rapids_and_rivers_api.FailedMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.OutgoingMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import com.github.navikt.tbd_libs.rapids_and_rivers_api.SentMessage
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class KveldskonsumentTest {
    @Volatile
    private var åpent = false
    private val konsumenter = CopyOnWriteArrayList<FakeKonsument>()
    private var feilVedKjøring: Throwable? = null
    private var feilVedOppretting: Throwable? = null
    private val rapid = StoppbarRapid()
    private val kveldskonsument =
        Kveldskonsument(
            erÅpent = { åpent },
            lagKonsument = {
                feilVedOppretting?.let { throw it }
                FakeKonsument(feilVedKjøring).also(konsumenter::add)
            },
            sjekkHvert = Duration.ofMillis(10),
        ).also(rapid::register)

    @AfterEach
    fun stoppKveldskonsumenten() {
        kveldskonsument.onShutdown(rapid)
    }

    @Test
    fun `konsumerer bare mens vinduet er åpent`() {
        kveldskonsument.onReady(rapid)
        Thread.sleep(100)
        assertEquals(0, konsumenter.size)

        åpent = true
        venterPå { konsumenter.size == 1 && konsumenter.single().kjører }
        Thread.sleep(100)
        assertEquals(1, konsumenter.size)

        åpent = false
        venterPå { konsumenter.single().stoppet }
    }

    @Test
    fun `lager en ny konsument hver gang vinduet åpner`() {
        kveldskonsument.onReady(rapid)

        åpent = true
        venterPå { konsumenter.size == 1 }
        åpent = false
        venterPå { konsumenter[0].stoppet }
        åpent = true
        venterPå { konsumenter.size == 2 && konsumenter[1].kjører }
    }

    @Test
    fun `stopper rapiden når konsumeringen feiler`() {
        feilVedKjøring = IllegalStateException("konsumeringen feilet")
        åpent = true

        kveldskonsument.onReady(rapid)

        venterPå { rapid.shutdownFullført }
    }

    @Test
    fun `stopper rapiden når konsumenten ikke kan lages`() {
        feilVedOppretting = IllegalStateException("kunne ikke lage konsumenten")
        åpent = true

        kveldskonsument.onReady(rapid)

        venterPå { rapid.shutdownFullført }
        assertEquals(0, konsumenter.size)
    }

    @Test
    fun `stopper konsumenten når rapiden stopper`() {
        åpent = true
        kveldskonsument.onReady(rapid)
        venterPå { konsumenter.size == 1 && konsumenter.single().kjører }

        kveldskonsument.onShutdown(rapid)

        assertTrue(konsumenter.single().stoppet)
        assertFalse(rapid.stoppet)
    }

    private fun venterPå(betingelse: () -> Boolean) {
        val frist = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(5)
        while (!betingelse()) {
            assertTrue(System.currentTimeMillis() < frist, "Betingelsen ble ikke oppfylt innen fristen")
            Thread.sleep(10)
        }
    }

    private class FakeKonsument(
        private val feil: Throwable?,
    ) : Konsument {
        private val stopp = CountDownLatch(1)

        @Volatile
        var kjører = false

        @Volatile
        var stoppet = false

        override fun run() {
            feil?.let { throw it }
            kjører = true
            stopp.await()
            kjører = false
            stoppet = true
        }

        override fun stop() {
            stopp.countDown()
        }
    }

    private class StoppbarRapid : RapidsConnection() {
        @Volatile
        var stoppet = false

        @Volatile
        var shutdownFullført = false

        override fun publish(messages: List<OutgoingMessage>): Pair<List<SentMessage>, List<FailedMessage>> = error("ikke i bruk")

        override fun publish(message: String) = error("ikke i bruk")

        override fun publish(
            key: String,
            message: String,
        ) = error("ikke i bruk")

        override fun rapidName() = "stoppbar"

        override fun start() {}

        override fun stop() {
            stoppet = true
            notifyShutdown()
            shutdownFullført = true
        }
    }
}
