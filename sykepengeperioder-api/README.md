# sparkel-sykepengeperioder-api

HTTP-API som gir utbetalte sykepengeperioder fra Infotrygd for én eller flere personer i et tidsrom.

## Integrasjoner

- **Mottar** kall fra Spesialist og Spøkelse, autentisert med Azure AD.
- **Henter** data fra replikaen av Infotrygd i Oracle, gjennom biblioteket [infotrygd](../infotrygd/README.md).

Appen kjører i FSS fordi replikaen ligger der. Behovene på rapiden besvarer [sparkel-sykepengeperioder](../sykepengeperioder/README.md).
