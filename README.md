# Sparkel

Mikrotjenester som svarer ut behov ved å hente data fra ulike registre.

De fleste appene lytter etter behov på rapiden, henter data fra én ekstern kilde og svarer med en løsning. Noen oversetter i stedet hendelser fra andre team til meldinger på rapiden. Hver app har en egen README med mer om integrasjonene.

## Apper

| App | Hva den gjør | Kilde |
|---|---|---|
| [aap](aap/README.md) | Svarer med perioder med arbeidsavklaringspenger | AAP |
| [aareg](aareg/README.md) | Svarer med arbeidsforhold og opplysninger om arbeidsgivere | Aa-registeret, Enhetsregisteret |
| [arbeidsgiver](arbeidsgiver/README.md) | Forteller arbeidsgiversiden når Spleis trenger opplysninger fra arbeidsgiveren | Rapiden |
| [dagpenger](dagpenger/README.md) | Svarer med perioder med dagpenger | Team Dagpenger |
| [dokumenter](dokumenter/README.md) | Henter søknader og inntektsmeldinger til visning i Speil | Flex, Team Helsearbeidsgiver |
| [egenansatt](egenansatt/README.md) | Svarer på om personen er skjermet | NOM |
| [gosys](gosys/README.md) | Svarer på om personen har åpne oppgaver i Gosys | Oppgave |
| [inntekt](inntekt/README.md) | Svarer med inntekter fra a-ordningen | Inntektskomponenten |
| [institusjonsopphold](institusjonsopphold/README.md) | Svarer med institusjonsopphold | INST2 |
| [medlemskap](medlemskap/README.md) | Svarer med vurdering av medlemskap i folketrygden | LovMe |
| [medlemskap-mock](medlemskap-mock/README.md) | Gir faste medlemskapssvar i dev | – |
| [oppgave-endret](oppgave-endret/README.md) | Forteller når oppgaver i Gosys er endret | Oppgave |
| [personinfo](personinfo/README.md) | Svarer med personopplysninger og varsler om dødsfall, adressebeskyttelse og nye identer | PDL |
| [representasjon](representasjon/README.md) | Svarer på om noen har fullmakt for personen | Representasjon |
| [skjermet-endret](skjermet-endret/README.md) | Forteller når skjermingen av en person endres | NOM |
| [sputnik](sputnik/README.md) | Svarer med foreldrepenger, pleiepenger, omsorgspenger og opplæringspenger | Abakus |
| [stoppknapp](stoppknapp/README.md) | Forteller når en veileder stanser automatisk behandling | iSYFO |
| [sykepengeperioder](sykepengeperioder/README.md) | Svarer med sykepenger utbetalt i Infotrygd | Infotrygd |
| [sykepengeperioder-api](sykepengeperioder-api/README.md) | HTTP-API for sykepenger utbetalt i Infotrygd | Infotrygd |
| [sykepengeperioder-mock](sykepengeperioder-mock/README.md) | Gir faste svar om Infotrygd-historikk i dev | – |
| [tilbakedatert](tilbakedatert/README.md) | Forteller når en tilbakedatert sykmelding er godkjent | Team Sykmelding |

Modulene [felles](felles) og [infotrygd](infotrygd/README.md) er biblioteker som appene deler.

## Legge til en ny gradle-modul

1. Lag en mappe og sørg for at det finnes en `build.gradle.kts` der, som tar i bruk
   `no.nav.sykepenger.kotlin` (bibliotek) eller `no.nav.sykepenger.deployable` (app)
2. Legg modulen inn i `include(...)` i `settings.gradle.kts`
3. Lag App.kt i `src/main/kotlin/no/nav/helse/sparkel/[app]`

## Legge til ny app

Hver app har sin egen `main-[app].yml`-workflow som bygger, tester, lager image med jib og
deployer med `nais apply`. Navnet på appen er prefikset med `sparkel-`, så navnet på
modulen skal være uten.

1. Gjør 'Legge til en ny gradle-modul', med `no.nav.sykepenger.deployable`.
   Mappenavnet korresponderer med appnavnet.
2. Sett `mainClass` og `imageName = "helse-sparkelapper-[app]"` i `sykepengerDeployable`-blokka.
3. Lag `.nais/sparkel-[app].yaml` med det som er likt i alle miljøer, og en mixin
   `.nais/sparkel-[app].[miljø].yaml` (f.eks. `dev-gcp`, `prod-gcp`) med det som er spesifikt
   for hvert miljø.
4. Lag `.github/workflows/main-[app].yml` etter mønster fra en eksisterende app, og legg
   den nye appen inn i `paths`-ekskluderingene i de andre `main-*.yml`-workflowene.
5. Push endringene

## Oppgradering av gradle wrapper

Finn nyeste versjon av gradle her: https://gradle.org/releases/

Kjør denne kommandoen for å oppdatere `gradle-wrapper.properties`:

`./gradlew wrapper --gradle-version <versjon>`

Kjør samme kommando en gang til for å laste ned eventuelt oppdaterte jar- og skript-filer.

## Hvorfor Sparkel?

Det ble tidlig klart at sykepenge-tjenesten ville måtte hente data fra en del forskjellige tjenester utenfor teamet (og etter hvert som Produktområde Helse ble grunnlagt, uten POet). Det ble også klart at det var svært mange forskjellige måter å hente denne dataen på. Noen tjenester tilbød http-apier, noen brukte GraphQL, noen brukte ActiveMQ, osv. Vi ønsket å slippe at våre kjerneapplikasjoner skulle måtte forholde seg til alle disse forskjellige protokollene, så vi laget et sett med mikrotjenester, der hver tjeneste skulle integrere mot én ekstern tjeneste hver. Dermed fikk hver mikrotjeneste én protokoll å forholde seg til, og kjerneapplikasjonene kunne bruke samme måte å hente data på uavhengig av kilde.

Vi tenkte at en slik harmonisering av grensesnitt fungerte som et lag sparkel over en ujevn vegg, så da var fellesnavnet for disse applikasjonene selvsagt: Sparkel.

## Henvendelser

Spørsmål knyttet til koden eller prosjektet kan stilles som issues her på GitHub.

### For NAV-ansatte

Interne henvendelser kan sendes via Slack i kanalen [#sykepenger-værsågod](https://nav-it.slack.com/archives/C019637N90X)
