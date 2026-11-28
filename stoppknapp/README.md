# sparkel-stoppknapp

Gir beskjed når en veileder i Modia sykefraværsoppfølging stanser automatisk behandling av sykepenger for en person.

## Integrasjoner

- **Mottar** stoppmeldinger fra iSYFO på topicen `teamsykefravr.apen-isyfo-stoppautomatikk`.
- **Sender** `stans_automatisk_behandling` på rapiden. Spesialist sørger da for at saker for personen går til manuell behandling.
