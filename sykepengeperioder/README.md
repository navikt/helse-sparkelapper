# sparkel-sykepengeperioder

Henter sykepenger som er utbetalt i Infotrygd, slik at Spleis kan ta hensyn til dem.

## Hva appen gjør

Svarer på behov om utbetalingshistorikk fra Infotrygd:

- `Sykepengehistorikk`: utbetalinger og inntekter, for eksempel til beregning av maksdato og for å oppdage overlapp.
- `HentInfotrygdutbetalinger`: utbetalte perioder.
- `SykepengehistorikkForFeriepenger`: grunnlaget for å beregne feriepenger.

## Integrasjoner

- **Mottar** behov fra rapiden, i praksis fra Spleis. Leser også `tbd.teknisk.v1`, der feriepengejobben i Spleis sender behov.
- **Henter** data fra replikaen av Infotrygd i Oracle, gjennom biblioteket [infotrygd](../infotrygd/README.md).
- **Svarer** med løsningen på rapiden.

Appen kjører i FSS fordi replikaen ligger der. I dev kan [sparkel-sykepengeperioder-mock](../sykepengeperioder-mock/README.md) brukes i stedet.
