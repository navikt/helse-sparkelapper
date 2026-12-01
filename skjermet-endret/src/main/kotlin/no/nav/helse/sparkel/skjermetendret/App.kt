package no.nav.helse.sparkel.skjermetendret

import com.github.navikt.tbd_libs.kafka.AivenConfig
import com.github.navikt.tbd_libs.kafka.ConsumerProducerFactory
import no.nav.helse.rapids_rivers.RapidApplication
import no.nav.sykepenger.libs.recordconsumer.register

fun main() {
    val env = System.getenv()
    val kafkaFactory = ConsumerProducerFactory(AivenConfig.default)
    RapidApplication
        .create(env)
        .apply {
            val håndterer = SkjermetEndretHåndterer(SkjermetEndretPubliserer(this))
            register(kafkaFactory.skjermetConsumer(håndterer))
        }.start()
}
