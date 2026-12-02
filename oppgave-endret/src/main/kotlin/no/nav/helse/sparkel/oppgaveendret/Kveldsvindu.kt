package no.nav.helse.sparkel.oppgaveendret

import java.time.LocalTime

/*
Pga risiko for dobbeltutbetaling med Infotrygd sjekker vi bare endringer i Gosys-oppgaver etter at spleis har stått
hele natten og oppfrisket historikk fra Infotrygd.

Gosys-oppgaver kan lukkes som et resultat av utbetaling i Infotrygd, og per i dag klarer ikke spleis/spesialist å
fange opp disse utbetalingene raskt nok. Når det er på plass kan dette vinduet fjernes.
 */
internal object Kveldsvindu {
    private val vindusåpning = LocalTime.of(21, 15)
    private val vinduslukking = LocalTime.of(21, 21)

    fun erÅpent(nå: LocalTime) = vindusåpning < nå && nå < vinduslukking
}
