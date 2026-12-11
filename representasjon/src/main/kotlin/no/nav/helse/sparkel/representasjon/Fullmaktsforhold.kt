package no.nav.helse.sparkel.representasjon

private val temaerSomGjelderSykepenger = setOf("SYK", "SYM", "*")

internal data class Fullmaktsforhold(
    val leserettigheter: Set<String>,
) {
    val gjelderSykepenger get() = leserettigheter.any { it in temaerSomGjelderSykepenger }
}

internal fun List<Fullmaktsforhold>.harFullmaktPåSykepenger(): Boolean = any { it.gjelderSykepenger }
