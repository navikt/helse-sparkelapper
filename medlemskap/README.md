# sparkel-medlemskap

Svarer på behovet `Medlemskap` med en vurdering av om personen er medlem i folketrygden.

## Integrasjoner

- **Mottar** behov fra rapiden, i praksis fra [sp-medlemskap](https://github.com/navikt/sp-medlemskap).
- **Henter** vurderingen fra LovMe (`medlemskap-sykepenger-listener`, Team Medlemskap).
- **Svarer** med løsningen på rapiden.

I dev kan [sparkel-medlemskap-mock](../medlemskap-mock/README.md) svare i stedet for LovMe.
