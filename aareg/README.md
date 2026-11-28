# sparkel-aareg

Henter arbeidsforhold fra Aa-registeret og opplysninger om arbeidsgivere fra Enhetsregisteret.

## Hva appen gjør

- Svarer på behov om arbeidsforhold (`Arbeidsforhold`, `ArbeidsforholdV2` og `AlleArbeidsforhold`). Spleis bruker dem blant annet til vilkårsprøving, og Speil til å vise arbeidsforhold.
- Svarer på behovet `Arbeidsgiverinformasjon` med navn og bransje for arbeidsgivere. Spesialist bruker det.
- Har et HTTP-endepunkt som slår opp navnet på en organisasjon. Speil kaller det.

## Integrasjoner

- **Mottar** behov fra rapiden og HTTP-kall fra Speil (Azure AD).
- **Henter** data fra Aa-registeret (`aareg-services`), Enhetsregisteret (`ereg-services`) og Felles kodeverk (`kodeverk-api`).
- **Svarer** med løsningen på rapiden.
