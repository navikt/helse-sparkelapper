package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.kafka.AivenConfig
import com.github.navikt.tbd_libs.kafka.ConsumerProducerFactory
import no.nav.helse.rapids_rivers.RapidApplication
import tools.jackson.databind.ObjectMapper
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.time.LocalTime
import java.time.ZoneId

internal val objectMapper: ObjectMapper = jacksonObjectMapper()

fun main() {
    val env = System.getenv()
    val topic = env.getValue("OPPGAVE_ENDRET_TOPIC")
    val erDev = env["NAIS_CLUSTER_NAME"] == "dev-gcp"
    val kafkaFactory = ConsumerProducerFactory(AivenConfig.default)
    RapidApplication
        .create(env)
        .apply {
            val publiserer = GosysOppgaveEndretPubliserer(this)
            register(
                Kveldskonsument(
                    erÅpent = { erDev || Kveldsvindu.erÅpent(LocalTime.now(ZoneId.of("Europe/Oslo"))) },
                    lagKonsument = { kafkaFactory.oppgaveEndretConsumer(topic, OppgaveEndretHåndterer(publiserer)) },
                ),
            )
        }.start()
}
