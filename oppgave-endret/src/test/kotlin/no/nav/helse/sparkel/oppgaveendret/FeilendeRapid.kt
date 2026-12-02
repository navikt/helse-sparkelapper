package no.nav.helse.sparkel.oppgaveendret

import com.github.navikt.tbd_libs.rapids_and_rivers_api.FailedMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.OutgoingMessage
import com.github.navikt.tbd_libs.rapids_and_rivers_api.RapidsConnection
import com.github.navikt.tbd_libs.rapids_and_rivers_api.SentMessage

internal class FeilendeRapid : RapidsConnection() {
    var forsøk = 0

    override fun publish(messages: List<OutgoingMessage>): Pair<List<SentMessage>, List<FailedMessage>> {
        forsøk++
        return emptyList<SentMessage>() to messages.mapIndexed { index, it -> FailedMessage(index, it, RuntimeException("feilet")) }
    }

    override fun publish(message: String) = error("ikke i bruk")

    override fun publish(
        key: String,
        message: String,
    ) = error("ikke i bruk")

    override fun rapidName() = "feilende"

    override fun start() {}

    override fun stop() {}
}
