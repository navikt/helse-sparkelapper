package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.kafka.ConsumerProducerFactory
import org.apache.kafka.clients.consumer.ConsumerConfig
import java.util.Properties

private const val GROUP_ID = "sparkel-oppgave-endret-v1"

internal fun ConsumerProducerFactory.oppgaveEndretConsumer(
    topic: String,
    håndterer: OppgaveEndretHåndterer,
): Konsument {
    val consumer =
        createRecordConsumer(
            groupId = GROUP_ID,
            topics = listOf(topic),
            properties =
                Properties().apply {
                    put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest")
                    put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "500")
                    put(ConsumerConfig.MAX_PARTITION_FETCH_BYTES_CONFIG, "5242880")
                },
            håndterer = håndterer::håndter,
        )
    return object : Konsument {
        override fun run() = consumer.run()

        override fun stop() = consumer.stop()
    }
}
