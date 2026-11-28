# sparkel-aap

Svarer på behovet `ArbeidsavklaringspengerV2` med perioder der personen har fått utbetalt arbeidsavklaringspenger (AAP).

Behovet har et tidsrom, og appen spør AAP bare om utbetalinger i det tidsrommet. Spleis bestemmer hvor langt tilbake det skal letes. Svaret er altså ikke all AAP-historikk for personen. Perioder uten sluttdato, for eksempel et vedtak som fortsatt løper, regnes til og med dagens dato.

## Integrasjoner

- **Mottar** behov fra rapiden, i praksis fra Spleis.
- **Henter** utbetalinger fra AAP sitt interne API (`api-intern` i namespace `aap`).
- **Svarer** med løsningen på rapiden.
