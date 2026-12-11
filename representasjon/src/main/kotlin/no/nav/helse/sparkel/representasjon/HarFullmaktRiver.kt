package no.nav.helse.sparkel.representasjon

import com.github.navikt.tbd_libs.rapids_and_rivers.JsonMessage
import com.github.navikt.tbd_libs.rapids_and_rivers.River
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageContext
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageMetadata
import com.github.navikt.tbd_libs.rapids_and_rivers_api.MessageProblems
import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import io.micrometer.core.instrument.MeterRegistry
import kotlinx.coroutines.runBlocking
import no.nav.sykepenger.libs.logging.loggError
import no.nav.sykepenger.libs.logging.loggInfo

internal class HarFullmaktRiver(
    rapidsConnection: RapidsConnection,
    private val representasjonClient: RepresentasjonClient,
) : River.PacketListener {
    init {
        River(rapidsConnection)
            .apply {
                precondition {
                    it.requireAll("@behov", listOf("HarFullmakt"))
                    it.forbid("@løsning")
                }
                validate {
                    it.requireKey("@id")
                    it.require("fødselsnummer") { fødselsnummer -> Identitetsnummer.fraString(fødselsnummer.asString()) }
                }
            }.register(this)
    }

    override fun onError(
        problems: MessageProblems,
        context: MessageContext,
        metadata: MessageMetadata,
    ) {
        loggError("Forstod ikke behov HarFullmakt", "problemer" to problems.toExtendedReport())
    }

    override fun onPacket(
        packet: JsonMessage,
        context: MessageContext,
        metadata: MessageMetadata,
        meterRegistry: MeterRegistry,
    ) {
        val id = packet["@id"].asString()
        val identitetsnummer = Identitetsnummer.fraString(packet["fødselsnummer"].asString())

        val fullmaktsforhold =
            try {
                runBlocking { representasjonClient.hentFullmaktsforhold(identitetsnummer) }
            } catch (e: Exception) {
                loggError("Fikk feil ved oppslag mot repr-api", e, "@id" to id, "fødselsnummer" to identitetsnummer.verdi)
                throw e
            }

        val harFullmakt = fullmaktsforhold.harFullmaktPåSykepenger()
        packet["@løsning"] = mapOf("HarFullmakt" to mapOf("harFullmakt" to harFullmakt))
        context.publish(packet.toJson())
        loggInfo("Besvarte behov HarFullmakt", "@id" to id, "harFullmakt" to harFullmakt.toString())
    }
}
