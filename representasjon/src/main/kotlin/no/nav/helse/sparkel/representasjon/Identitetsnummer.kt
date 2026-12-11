package no.nav.helse.sparkel.representasjon

@JvmInline
internal value class Identitetsnummer private constructor(
    val verdi: String,
) {
    override fun toString() = "Identitetsnummer(***)"

    companion object {
        fun fraString(identitetsnummer: String): Identitetsnummer {
            require(identitetsnummer.matches(Regex("\\d{11}"))) { "Identitetsnummer må bestå av nøyaktig 11 siffer" }
            return Identitetsnummer(identitetsnummer)
        }
    }
}
