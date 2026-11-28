# sparkel-sykepengeperioder-mock

Gir faste svar på behovene `Sykepengehistorikk` og `HentInfotrygdutbetalinger` i dev, slik at vi kan teste saker med historikk i Infotrygd.

## Hva appen gjør

- Tar imot historikken en person skal ha, gjennom HTTP-endepunkter. [spleis-testdata](https://github.com/navikt/helse-spleis-testdata) bruker dem.
- Svarer på behovene på rapiden med historikken som er satt opp for personen.

Kjører bare i dev-gcp.
