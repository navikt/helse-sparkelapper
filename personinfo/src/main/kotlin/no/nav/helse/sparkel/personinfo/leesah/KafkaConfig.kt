package no.nav.helse.sparkel.personinfo.leesah

import com.github.navikt.tbd_libs.kafka.ConsumerProducerFactory
import org.apache.kafka.clients.consumer.ConsumerConfig
import org.apache.kafka.common.serialization.ByteArrayDeserializer
import java.util.Properties

private const val LEESAH_TOPIC = "pdl.leesah-v1"
private const val GROUP_ID = "sparkel-personinfo-v1"

internal fun ConsumerProducerFactory.personhendelseConsumer(håndterer: PersonhendelseHåndterer) =
    createRecordConsumer(
        groupId = GROUP_ID,
        topics = listOf(LEESAH_TOPIC),
        keyDeserializer = ByteArrayDeserializer(),
        valueDeserializer = PersonhendelseAvroDeserializer(),
        properties =
            Properties().apply {
                put("specific.avro.reader", "true")
                put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "none")
                put(ConsumerConfig.MAX_POLL_RECORDS_CONFIG, "200")
            },
        håndterer = håndterer::håndter,
    )
