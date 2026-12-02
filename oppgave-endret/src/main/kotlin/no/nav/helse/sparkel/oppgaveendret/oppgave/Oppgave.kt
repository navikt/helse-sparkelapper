package no.nav.helse.sparkel.oppgaveendret.oppgave

import com.github.navikt.tbd_libs.rapids_and_rivers.isMissingOrNull
import no.nav.helse.sparkel.oppgaveendret.oppgave.Identtype.FOLKEREGISTERIDENT
import no.nav.sykepenger.libs.logging.navngittLogger
import tools.jackson.databind.JsonNode

enum class Identtype {
    // FNR eller DNR
    FOLKEREGISTERIDENT,
    NPID,
    ORGNR,
    SAMHANDLERNR,
}

data class Oppgave(
    internal val id: Long,
    private val tema: String,
    internal val ident: String,
    private val identtype: Identtype,
) {
    internal fun erRelevant() = tema == relevantTema && identtype == FOLKEREGISTERIDENT

    companion object {
        private const val relevantTema = "SYK"
        private val logg = navngittLogger(Oppgave::class.java.name)

        fun fromJson(jsonNode: JsonNode): Oppgave? {
            val oppgaveId = jsonNode.path("oppgave").path("oppgaveId").asLong()
            val brukerJson =
                jsonNode.path("oppgave").path("bruker").let {
                    if (it.isMissingOrNull()) null else it
                } ?: kotlin.run {
                    logg.info("Mangler bruker for oppgave", "oppgaveId" to oppgaveId.toString())
                    return null
                }
            return Oppgave(
                oppgaveId,
                jsonNode
                    .path("oppgave")
                    .path("kategorisering")
                    .path("tema")
                    .asString(),
                brukerJson.path("ident").asString(),
                enumValueOf(
                    jsonNode
                        .path("oppgave")
                        .path("bruker")
                        .path("identType")
                        .asString(),
                ),
            )
        }
    }
}
