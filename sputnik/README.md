# sparkel-sputnik

Svarer på behov om ytelser fra Team Foreldrepenger og Team Sykdom i familien:

- `Foreldrepenger`
- `Pleiepenger`
- `Omsorgspenger`
- `Opplæringspenger`

Svarene brukes til å finne perioder der personen har fått en annen ytelse samtidig med sykepenger.

## Tidsrom

Hvert behov har sitt eget tidsrom, og tidsrommene kan være forskjellige. Kommer flere av behovene i samme melding, gjør appen ett kall til Abakus for et tidsrom som dekker alle. Deretter svarer den hvert behov bare med perioder som overlapper tidsrommet til det behovet. Svaret er altså ikke all historikk for personen.

## Integrasjoner

- **Mottar** behov fra rapiden, blant annet fra Spleis og Spesialist.
- **Henter** ytelsene fra Abakus (`fpabakus`, Team Foreldrepenger). Abakus har data både fra Foreldrepenger og fra K9.
- **Svarer** med løsningene på rapiden.
