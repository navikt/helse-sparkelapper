# sparkel-medlemskap-mock

Gir faste svar på behovet `Medlemskap` i dev, slik at vi kan teste ulike medlemskapsvurderinger uten å være avhengig av LovMe.

## Hva appen gjør

- Leser `mock_medlemskap_avklaring`-meldinger fra rapiden. De sier hvilket svar en person skal få. [spleis-testdata](https://github.com/navikt/helse-spleis-testdata) sender dem.
- Svarer på behovet `Medlemskap` for personer som har fått et slikt svar. Andre personer svarer den ikke for. Dem svarer [sparkel-medlemskap](../medlemskap/README.md).

Kjører bare i dev-gcp.
