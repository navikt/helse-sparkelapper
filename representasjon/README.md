# sparkel-representasjon

Svarer på behovene `Fullmakt` og `HarFullmakt`: om noen har fullmakt til å handle på vegne av personen.

`HarFullmakt` svarer bare ja eller nei på om personen har en aktiv fullmakt på sykepenger, og bruker v2 av `repr-api`. `Fullmakt` bruker v1 og fjernes før v1 slås av.

Spesialist bruker svaret til å vise saksbehandleren at personen har en fullmektig.

## Integrasjoner

- **Mottar** behov fra rapiden, sendt av Spesialist.
- **Henter** fullmakter fra Representasjon (`repr-api`).
- **Svarer** med løsningen på rapiden.
