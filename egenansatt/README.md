# sparkel-egenansatt

Svarer på behovet `EgenAnsatt`: om personen er skjermet, altså om personen er ansatt i Nav eller av andre grunner skal ha ekstra skjerming.

Spesialist bruker svaret til å styre tilgangen til saken.

## Integrasjoner

- **Mottar** behov fra rapiden.
- **Henter** skjermingsstatus fra NOM (`skjermede-personer-pip`).
- **Svarer** med løsningen på rapiden.

Endringer i skjermingen etter at saken er opprettet, fanger [sparkel-skjermet-endret](../skjermet-endret/README.md) opp.
