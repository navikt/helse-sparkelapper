# sparkel-skjermet-endret

Forteller Spesialist når skjermingen av en person endres, for eksempel når personen begynner eller slutter i Nav.

## Integrasjoner

- **Mottar** endringer fra NOM på topicen `nom.skjermede-personer-status-v1`.
- **Sender** `endret_skjermetinfo` på rapiden. Spesialist oppdaterer da tilgangen til saken.

Skjermingsstatusen når saken opprettes, henter [sparkel-egenansatt](../egenansatt/README.md).
