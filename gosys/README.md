# sparkel-gosys

Svarer på behovet `ÅpneOppgaver`: om personen har åpne oppgaver i Gosys på tema sykepenger.

Spesialist bruker svaret til å varsle saksbehandleren om at det finnes oppgaver i Gosys som kan påvirke saken. Noen typer oppgaver skal ikke gi varsel. De er listet i koden, og [`gjelder.md`](gjelder.md) har oversikten over alle «gjelder»-verdiene for tema SYK.

## Integrasjoner

- **Mottar** behov fra rapiden, sendt av Spesialist.
- **Henter** alle identene til personen fra Speed, og åpne oppgaver fra Oppgave-API-et (Gosys).
- **Svarer** med løsningen på rapiden.

Endringer i oppgavene etter at saken er opprettet, fanger [sparkel-oppgave-endret](../oppgave-endret/README.md) opp.
