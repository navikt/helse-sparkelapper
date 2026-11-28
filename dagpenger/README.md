# sparkel-dagpenger

Svarer på behovet `DagpengerV2` med perioder der personen har fått dagpenger.

Behovet har et tidsrom, og appen spør Team Dagpenger bare om perioder i det tidsrommet. Spleis bestemmer hvor langt tilbake det skal letes. Svaret er altså ikke all dagpengehistorikk for personen.

## Integrasjoner

- **Mottar** behov fra rapiden, i praksis fra Spleis.
- **Henter** dagpengeperioder fra Team Dagpenger sitt datadelings-API (`dp-datadeling`).
- **Svarer** med løsningen på rapiden.
