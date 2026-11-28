# sparkel-arbeidsgiver

Forteller arbeidsgiversiden når Spleis trenger opplysninger fra arbeidsgiveren, og hva som skjer med forespørselen etterpå.

## Hva appen gjør

Appen lytter etter hendelser fra Spleis på rapiden og oversetter dem til meldinger for Team Helsearbeidsgiver:

- Spleis trenger opplysninger fra arbeidsgiveren, for eksempel inntekt, refusjon eller arbeidsgiverperiode.
- Spleis trenger ikke lenger opplysninger fra arbeidsgiveren.
- En inntektsmelding er håndtert. Appen henter da id-en til inntektsmeldingen fra Spedisjon.
- En vedtaksperiode er forkastet.

## Integrasjoner

- **Mottar** hendelser fra rapiden, sendt av Spleis.
- **Henter** id-en til inntektsmeldingen fra Spedisjon.
- **Sender** meldinger til topicen `tbd.arbeidsgiveropplysninger`, som `helsearbeidsgiver-bro-sykepenger` leser. Topicen er definert i [`.nais/arbeidsgiveropplysninger.yaml`](../.nais/arbeidsgiveropplysninger.yaml).
