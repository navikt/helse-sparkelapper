# sparkel-tilbakedatert

Forteller Spesialist når en tilbakedatert sykmelding er ferdig vurdert og godkjent.

## Integrasjoner

- **Mottar** sykmeldinger fra Team Sykmelding (TSM) på topicen `tsm.sykmeldinger`.
- **Sender** `tilbakedatering_behandlet` på rapiden når en tilbakedatering er godkjent. Spesialist bruker meldingen til å fjerne varselet om tilbakedatering.
