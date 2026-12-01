package no.nav.helse.sparkel.skjermetendret

import com.github.navikt.tbd_libs.kafka.ConsumerProducerFactory
import org.apache.kafka.clients.consumer.ConsumerConfig
import java.util.Properties

const val SKJERMET_TOPIC = "nom.skjermede-personer-status-v1"
private const val GROUP_ID = "sparkel-skjermet-endret-v1"

internal fun ConsumerProducerFactory.skjermetConsumer(håndterer: SkjermetEndretHåndterer) =
    createRecordConsumer(
        groupId = GROUP_ID,
        topics = listOf(SKJERMET_TOPIC),
        properties =
            Properties().apply {
                put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest")
                put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "100")
            },
        håndterer = håndterer::håndter,
    )
