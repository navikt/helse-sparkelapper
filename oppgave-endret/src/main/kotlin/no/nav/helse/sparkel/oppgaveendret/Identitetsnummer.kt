package no.nav.helse.sparkel.oppgaveendret

internal sealed interface Identitetsnummer {
    val value: String

    companion object {
        fun fraString(identitetsnummer: String): Identitetsnummer {
            val førsteSiffer = identitetsnummer.first().digitToInt()
            return when (førsteSiffer) {
                in 4..7 -> DNummer(identitetsnummer)
                in 0..3 -> Fødselsnummer(identitetsnummer)
                else -> error("Identitetsnummeret er ikke gyldig")
            }
        }
    }
}

internal data class Fødselsnummer(
    override val value: String,
) : Identitetsnummer

internal data class DNummer(
    override val value: String,
) : Identitetsnummer
