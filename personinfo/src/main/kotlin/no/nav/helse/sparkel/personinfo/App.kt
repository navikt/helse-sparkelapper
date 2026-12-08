package no.nav.helse.sparkel.personinfo

import com.github.navikt.tbd_libs.azure.createAzureTokenClientFromEnvironment
import com.github.navikt.tbd_libs.kafka.AivenConfig
import com.github.navikt.tbd_libs.kafka.ConsumerProducerFactory
import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import com.github.navikt.tbd_libs.speed.SpeedClient
import no.nav.helse.rapids_rivers.RapidApplication
import no.nav.helse.sparkel.personinfo.leesah.PersonhendelseHåndterer
import no.nav.helse.sparkel.personinfo.leesah.personhendelseConsumer
import no.nav.sykepenger.libs.recordconsumer.register
import tools.jackson.module.kotlin.jacksonObjectMapper
import java.net.http.HttpClient
import java.time.Duration

fun main() {
    val app = createApp(System.getenv())
    app.start()
}

internal fun createApp(env: Map<String, String>): RapidsConnection {
    val azureClient = createAzureTokenClientFromEnvironment(env)
    val objectMapper = jacksonObjectMapper()
    val speedClient =
        SpeedClient(
            httpClient = HttpClient.newHttpClient(),
            objectMapper = objectMapper,
            tokenProvider = azureClient,
        )
    val personinfoService = PersoninfoService(speedClient)
    val kafkaFactory = ConsumerProducerFactory(AivenConfig.default)

    return RapidApplication.create(env).apply {
        val personhendelseHåndterer =
            PersonhendelseHåndterer(
                rapidsConnection = this,
                hentFødselsnummerOgAktørId = speedClient::hentFødselsnummerOgAktørId,
                hentHistoriskeFødselsnumre = speedClient::hentHistoriskeFødselsnumre,
                cacheTimeout = Duration.ofSeconds(5),
            )
        register(kafkaFactory.personhendelseConsumer(personhendelseHåndterer))
        HentPersoninfoV2Løser(this, personinfoService, objectMapper)
        HentIdenterLøser(this, speedClient)
        Vergemålløser(this, personinfoService)
    }
}
