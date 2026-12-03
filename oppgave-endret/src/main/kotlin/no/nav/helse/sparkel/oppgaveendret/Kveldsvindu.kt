package no.nav.helse.sparkel.oppgaveendret

import java.time.LocalTime

/*
Pga risiko for dobbeltutbetaling med Infotrygd sjekker vi endringer i Gosys-oppgaver bare én gang om kvelden, ikke
i sanntid.

Gosys-oppgaver kan lukkes som et resultat av utbetaling i Infotrygd. Spleis får endringer fra Infotrygd omtrent i
sanntid, men med noen minutters forsinkelse. Hvis vi sendte meldingen med en gang oppgaven ble lukket, kunne spesialist
godkjenne automatisk før spleis visste om utbetalingen i Infotrygd. Ved å vente til kvelden har spleis fått med seg
utbetalingene.
 */
internal object Kveldsvindu {
    private val vindusåpning = LocalTime.of(21, 15)
    private val vinduslukking = LocalTime.of(21, 21)

    fun erÅpent(nå: LocalTime) = vindusåpning < nå && nå < vinduslukking
}
