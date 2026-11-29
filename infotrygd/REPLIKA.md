# Infotrygd-replikaen

Modulen `infotrygd` leser sykepengedata fra replikaen av Infotrygd i Oracle. Her står det vi vet om tabellene og kolonnene vi bruker, og hvor vi vet det fra. Skjemaet heter `INFOTRYGD_SPQ` i Q1. Tabellene skal være like i prod, men det har vi ikke sjekket.

> **Forbehold:** Dokumentasjonen er satt sammen av Team SAS med hjelp av en kodeagent, ut fra kildene under. Team Infotrygd har ikke kvalitetssikret den, og den kan ha feil. Rett den når du finner noe som ikke stemmer, og oppgi kilden.

Kilder:

- **I**: Informasjonsmodellen fra Team Infotrygd, *IT16_SP MOD*. Den beskriver feltene i `hentSykepengerListe` i infotrygd-facade.
- **S**: Koden i Sparkel (`PeriodeDAO`, `UtbetalingDAO`, `Fnr`, `Datotolker`).
- **T**: Svar fra Team Infotrygd.
- **R**: Spørringer mot replikaen i november 2026.
- **C**: Feltdefinisjonen for IS-basen i Confluence, vedlegget *IS-basen definisjonen.xlsx* på siden [IS-basen: felt definisjon (samt endringer)](https://confluence.adeo.no/spaces/TITR/pages/292389177/IS-basen+felt+definisjon+samt+endringer) fra 2018, og kopiboken for `IS10` i en kompileringsliste fra 2014 (`K278U456`). Feltnavnene står der med bindestrek, for eksempel `IS10-TIDSYK-KODE`.

Kolonner som ikke er forklart, er ikke dokumentert ennå.

## Felles for tabellene `IS_*`

- Datoer lagres som tall på formen `ÅÅÅÅMMDD`. `0` betyr at datoen mangler. Sparkel tolker tall under `10101` som manglende dato. (S)
- `F_NR` er fødselsnummeret på formen `ÅÅMMDD` + personnummer, altså med dag og år byttet om. `T_LOPENR_FNR.PERSONNR` bruker vanlig form, `DDMMÅÅ` + personnummer. (S, R)

## `IS_PERIODE_10`

Én rad per sykmeldingsperiode for en person. Utbetalingene i `IS_UTBETALING_15` og inntektene i `IS_INNTEKT_13` peker på sykmeldingsperioden med `F_NR` og `IS10_ARBUFOER_SEQ`. Tabellen har også helseopplysninger, for eksempel diagnose. Dem leser ikke Sparkel.

| Kolonne | Forklaring | Kilde |
|---|---|---|
| `F_NR` | Fødselsnummeret, se over | S |
| `IS10_ARBUFOER_SEQ` | Identifiserer sykmeldingsperioden sammen med `F_NR`. Verdien er `99999999 − IS10_ARBUFOER`, altså første dag i sykmeldingsperioden sortert baklengs. Det gjaldt alle de 4,46 millioner periodene fra 2024 i Q1 | S, R |
| `IS10_ARBUFOER` | Første dag i sykmeldingsperioden. Brukes som skjæringstidspunkt for alle utbetalingene i perioden. Manglet ikke for noen utbetalte rader i november 2026 | I, R |
| `IS10_ARBUFOER_TOM` | Siste dag i sykmeldingsperioden | I |
| `IS10_UFOEREGRAD` | Sykmeldingsgraden i prosent | I |
| `IS10_MAX` | Maksdatoen, «hvor lenge rettigheter varer til». Regnes ut fra `IS10_UTBET_FOM`, `IS10_ANT_STOENADSDAGER`, `IS10_TIDSYK` og ferie, se [Maksdato](#maksdato) | I, C, R |
| `IS10_UTBET_FOM`, `IS10_UTBET_TOM` | Første og siste dag med utbetaling i sykmeldingsperioden | R |
| `IS10_ANT_STOENADSDAGER` | Antall sykepengedager personen har rett til: 248, 250 eller 260 (folketrygdloven § 8-12), eller 60 for personer mellom 67 og 70 år, se [Antall sykepengedager](#antall-sykepengedager-is10_ant_stoenadsdager). Feltet het `IS10-ANT-STOENADSUKER` fram til 1998 | C, R |
| `IS10_TIDSYK` | Antall sykepengedager brukt før sykmeldingsperioden, «antall dager som fortsatt skal telles med ifm. rettigheter for sykepenger». Se [Brukte dager](#brukte-dager-is10_tidsyk) | C, R |
| `IS10_TIDSYK_KODE` | Hvem som har regnet ut `IS10_TIDSYK`: `M` (`IS10-TIDSYK-MASKINELT`) når Infotrygd har regnet det ut, og `T` (`IS10-TIDSYK-TRYGDEKONTOR`) når kontoret har satt det for hånd. Med `T` avviker `IS10_TIDSYK` oftere fra den løpende summen | C, R |
| `IS10_ARBPER` | Om sykmeldingen er innenfor arbeidsgiverperioden eller etter. `J` når arbeidsgiveren betaler de første 16 dagene. Ellers `N`. `N` gir ikke 260 dager: de fleste arbeidstakere med `N` har 248 | I, C, S, R |
| `IS10_FERIE_FOM`, `IS10_FERIE_TOM` | Første ferieperiode | I |
| `IS10_FERIE_FOM2`, `IS10_FERIE_TOM2` | Andre ferieperiode | I |
| `IS10_FERIEDAGER_PERIODE` | Antall feriedager hittil, altså innenfor utbetalingsperioden (`IS10_UTBET_FOM`–`IS10_UTBET_TOM`). Ferie skyver maksdatoen og teller ikke som brukte dager | C, R |
| `IS10_FERIEDAGER_PLANLAGT` | Antall dager med planlagt ferie fram i tid | C |
| `IS10_AARSAK_FORSKYV` | Årsak til forskyvning. Definert for foreldrepenger, men utfylt også for sykepenger, se [Årsak til forskyvning](#årsak-til-forskyvning-is10_aarsak_forskyv) | C, R |
| `IS10_STANS` | Kode for stansårsak. En av kodene er `MAX` (`IS10-MAX-UTBET`), trolig at maksdatoen er nådd | I, C |
| `IS10_UNNTAK_AKTIVITET` | Kode for unntak fra aktivitetsplikten | I |
| `IS10_ARBKAT`, `IS10_ARBKAT_99` | Kode for arbeidskategori | I |
| `IS10_SANKSJON_FOM`, `IS10_SANKSJON_TOM` | Periode med planlagt sanksjon, altså stopp i utbetalingen | I |
| `IS10_SANKSJONSDAGER` | Antall dager med sanksjon | I |
| `IS10_SANKSJON_BEKREFTET` | Om sanksjonen er bekreftet | I |
| `IS10_STOPPDATO` | Avslutningsdato. Brukes til å forkorte en periode som er registrert tidligere | I |
| `IS10_LEGENAVN` | Sykmelderen | I |
| `IS10_BEHDATO` | Datoen sykmelderen behandlet personen | I |
| `IS10_SKADEART` | Kode for yrkesskade | I |
| `IS10_SKDATO` | Datoen skaden skjedde | I |
| `IS10_SKM_MOTT` | Datoen skademeldingen ble mottatt | I |
| `IS10_STOENADS_TYPE` | To mellomrom betyr sykepenger. Sparkel leser bare disse | S |
| `IS10_ARENA_F226` | `J` når melding F226 om oppfølging av sykepenger er sendt til Arena | C |
| `IS10_FRISK` | Status for utbetalingen i saken: tom (løpende), `A` (avvist), `B` (barn), `D` (dødssyk), `E` (egenmelding), `F` (friskmeldt), `H` (historikk), `P` (passiv) eller `T` (tilbakekjørt). Sparkel hopper over rader med `H`. En rad med `H` kan ha samme `IS10_ARBUFOER_SEQ` som en annen rad, eller stå alene med `IS10_UTBET_FOM` og `IS10_UTBET_TOM` uten rader i `IS_UTBETALING_15`. Dagene i en slik periode teller likevel som brukt i `IS10_TIDSYK` | C, S, R |

## `IS_UTBETALING_15`

Én rad per utbetalingsperiode, og rader for ferie, opphold og sanksjon. Radene peker på sykmeldingsperioden med `F_NR` og `IS10_ARBUFOER_SEQ`.

| Kolonne | Forklaring | Kilde |
|---|---|---|
| `F_NR` | Fødselsnummeret, se over | S |
| `IS10_ARBUFOER_SEQ` | Sykmeldingsperioden raden hører til | S |
| `IS15_UTBETFOM_SEQ` | Ser ut til å være `99999999 − IS15_UTBETFOM`. Det er ikke sjekket for alle rader | R |
| `IS15_UTBETFOM`, `IS15_UTBETTOM` | Perioden raden gjelder | I |
| `IS15_UTBETDATO` | Datoen utbetalingen ble gjort. Kan mangle | I |
| `IS15_ARBGIVNR` | Organisasjonsnummeret til arbeidsgiveren. Sparkel bruker det bare når det har 9 siffer | S |
| `IS15_DSATS` | Dagsatsen i kroner, gradert. Det er satsen for hver dag fra mandag til fredag, også helligdager: det årlige grunnlaget delt på 260. Ferieradene vi har sett, har dagsats 0 | I, R |
| `IS15_GRAD` | Utbetalingsgraden i prosent. Tekst, kan være blank | I, S |
| `IS15_OP` | Kode for oppgjørstype | I |
| `IS15_TYPE` | Kode for periodetype, se under | I |
| `IS15_KORR` | Rader med `KORR` er korrigert, og Sparkel hopper over dem | S |
| `IS15_BRUKERID` | Saksbehandleren | I |

Periodetypene (`IS15_TYPE`):

| Kode | Tekst | Mottaker |
|---|---|---|
| `0` | Utbetaling | Personen |
| `1` | Reduksjon medlem | Personen |
| `2` | Etterbetaling, økt lønn | |
| `3` | Etterbetaling, inntekt mangler | |
| `4` | Kontert regnskap | |
| `5` | Refusjon til arbeidsgiver (`IS15-ARB-REF`) | Arbeidsgiveren |
| `6` | Reduksjon refusjon | Arbeidsgiveren |
| `7` | Tilbakeført | |
| `8` | Konvertert | |
| `9` | Ferie eller ferie retur | |
| `O` | Opphold eller opphold retur | |
| `S` | Sanksjon eller sanksjon retur | |

Sparkel gir bare typene 0, 1, 5 og 6, med mindre den som kaller, ber om alle typene. Type 1 og 6 er nesten ikke i bruk: i Q1 var det én rad av hver fra 2020. De har positiv dagsats og overlapper ingen rad av type 0 eller 5, så de regnes som vanlige utbetalinger. (R)

### Utbetalt beløp

Replikaen har ikke beløpet som ble utbetalt. Det regnes ut per rad av type 0, 1, 5 og 6:

> dagsats × (antall dager fra mandag til fredag i `IS15_UTBETFOM`–`IS15_UTBETTOM`, også helligdager − antall dager fra mandag til fredag i ferierader (type 9) for samme sykmeldingsperiode som overlapper raden)

Feriedager er ikke utbetalt. Infotrygd deler vanligvis utbetalingen rundt ferien, men en utbetalingsrad kan også ha en ferierad inni seg. Da er feriedagene trukket fra. (T, R)

Ferieradene har ikke organisasjonsnummer, så ferien gjelder alle utbetalingene i sykmeldingsperioden, uansett arbeidsgiver. I Q1 var det rundt 60 000 ferierader fra 2024, og rundt 270 av dem lå inni en utbetalingsrad. (R)

## Antall sykepengedager (`IS10_ANT_STOENADSDAGER`)

Kvoten (`IS10_ANT_STOENADSDAGER`) er antall dager med sykepenger personen har rett til, og den brukes i regelen for maksdato. Regelen under er funnet ved å sammenligne feltene i Q1. Den er ikke bekreftet av Team Infotrygd. (R)

Folketrygdloven § 8-12 gir 248 dager til arbeidstakere, selvstendig næringsdrivende og frilansere, 250 dager til andre medlemmer og 260 dager når trygden betaler de første 16 kalenderdagene. Medlemmer mellom 67 og 70 år får 60 dager (§ 8-51).

Feltet har nesten alltid verdien 60, 248, 250 eller 260. Denne regelen gir samme verdi som feltet for 152 221 av 152 995 perioder fra 2015 og senere (99,5 %) (R):

1. Personen har fylt 67 år ved `IS10_ARBUFOER` → 60. Dette stemte for alle periodene vi så på, og ingen yngre personer hadde 60.
2. Arbeidstaker (`IS10_ARBKAT` `01`, `04`, `09`, `12`, `15` eller `27`) → 248.
3. Første utbetaling er samme dag som `IS10_ARBUFOER`, altså betaler trygden fra første dag → 260.
4. Ellers → 250 for `06` (arbeidsledig), `07` (inaktiv), `22` og `23` (A-løyse), og 248 for de andre arbeidskategoriene.

Regel 3 passer med §§ 8-12 og 8-49: Arbeidsledige med dagpenger får sykepenger fra første dag og har nesten alltid 260 dager. Inaktive får sykepenger fra dag 15 (§ 8-47), og har nesten alltid 250 dager. For arbeidstakere sier ikke `IS10_ARBUFOER` = `IS10_UTBET_FOM` at trygden har betalt fra første sykedag. Det skjer også når perioden fortsetter en tidligere periode. Derfor gjelder regel 2 før regel 3.

Det hjelper ikke å la kvoten følge med fra forrige periode når periodene ligger tett. Da treffer regelen sjeldnere (99,3 %).

De fleste periodene som ikke treffer, er arbeidstakere med 260 dager, eller selvstendige og kombinasjonskategorier (`02`, `03`, `13`) med 248 dager selv om første utbetaling var på første sykedag.

### Eksempel: Regn ut kvoten for én person

Spørringen regner ut kvoten etter regelen over og viser den ved siden av `IS10_ANT_STOENADSDAGER`, én rad per sykmeldingsperiode. `:fnr` er fødselsnummeret på vanlig form (`DDMMÅÅ` + personnummer). Spørringen gjør det om til formen i `F_NR`. Kolonnen `regel` viser hvilken av de fire reglene som ga kvoten. Fødselsdatoen utledes fra `F_NR`: dag og måned regnes modulo 40 for å håndtere D- og H-nummer, og personer med individnummer 500 eller høyere og år under 40 regnes som født etter 2000.

```sql
WITH param AS (
    SELECT SUBSTR(:fnr, 5, 2) || SUBSTR(:fnr, 3, 2) || SUBSTR(:fnr, 1, 2) || SUBSTR(:fnr, 7, 5) AS f_nr
    FROM dual
),
perioder AS (
    SELECT
        p.IS10_ARBUFOER,
        p.IS10_UTBET_FOM,
        p.IS10_UTBET_TOM,
        p.IS10_ARBKAT,
        p.IS10_ARBPER,
        p.IS10_FRISK,
        p.IS10_MAX,
        p.IS10_ANT_STOENADSDAGER,
        TO_DATE(TO_CHAR(p.IS10_ARBUFOER) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS arbufoer_dato,
        TO_DATE(
            CASE
                WHEN TO_NUMBER(SUBSTR(p.F_NR, 7, 3)) >= 500 AND TO_NUMBER(SUBSTR(p.F_NR, 1, 2)) < 40 THEN '20'
                ELSE '19'
            END
            || SUBSTR(p.F_NR, 1, 2)
            || LPAD(MOD(TO_NUMBER(SUBSTR(p.F_NR, 3, 2)), 40), 2, '0')
            || LPAD(MOD(TO_NUMBER(SUBSTR(p.F_NR, 5, 2)), 40), 2, '0')
            DEFAULT NULL ON CONVERSION ERROR,
            'YYYYMMDD'
        ) AS foedselsdato
    FROM INFOTRYGD_SPQ.IS_PERIODE_10 p
    JOIN param ON p.F_NR = param.f_nr
    WHERE p.IS10_STOENADS_TYPE = '  '
),
beregnet AS (
    SELECT
        perioder.*,
        CASE
            WHEN ADD_MONTHS(foedselsdato, 67 * 12) <= arbufoer_dato THEN 60
            WHEN IS10_ARBKAT IN ('01', '04', '09', '12', '15', '27') THEN 248
            WHEN IS10_UTBET_FOM = IS10_ARBUFOER THEN 260
            WHEN IS10_ARBKAT IN ('06', '07', '22', '23') THEN 250
            ELSE 248
        END AS beregnet_kvote,
        CASE
            WHEN ADD_MONTHS(foedselsdato, 67 * 12) <= arbufoer_dato THEN '1: fylt 67'
            WHEN IS10_ARBKAT IN ('01', '04', '09', '12', '15', '27') THEN '2: arbeidstaker'
            WHEN IS10_UTBET_FOM = IS10_ARBUFOER THEN '3: utbetaling fra første dag'
            WHEN IS10_ARBKAT IN ('06', '07', '22', '23') THEN '4: 250-kategori'
            ELSE '4: øvrige'
        END AS regel
    FROM perioder
)
SELECT
    IS10_ARBUFOER,
    IS10_UTBET_FOM,
    IS10_UTBET_TOM,
    IS10_ARBKAT,
    IS10_ARBPER,
    IS10_FRISK,
    FLOOR(MONTHS_BETWEEN(arbufoer_dato, foedselsdato) / 12) AS alder_ved_arbufoer,
    regel,
    beregnet_kvote,
    IS10_ANT_STOENADSDAGER AS lagret_kvote,
    CASE WHEN beregnet_kvote = IS10_ANT_STOENADSDAGER THEN 'LIK' ELSE 'ULIK' END AS treff,
    IS10_MAX
FROM beregnet
ORDER BY IS10_ARBUFOER DESC, IS10_UTBET_FOM DESC
```

## Maksdato

Maksdatoen (`IS10_MAX`) kan i nesten alle sykmeldingsperioder regnes ut fra feltene på perioden. Regelen under er funnet ved å sammenligne feltene i Q1. Den er ikke bekreftet av Team Infotrygd, og vi vet ikke om Infotrygd regner ut maksdatoen på denne måten. (R)

Ukedager er mandag–fredag, også helligdager.

### Regelen

`IS10_MAX` er ukedag nummer *n* regnet fra `IS10_UTBET_FOM`, der `IS10_UTBET_FOM` er dag 1:

> *n* = `IS10_ANT_STOENADSDAGER` − `IS10_TIDSYK` + ferie

Se [Antall sykepengedager](#antall-sykepengedager-is10_ant_stoenadsdager) for kvoten og [Brukte dager](#brukte-dager-is10_tidsyk) for `IS10_TIDSYK`.

Ferie er summen av tre tall:

- `IS10_FERIEDAGER_PERIODE`, som ser ut til å telle ferien innenfor `IS10_UTBET_FOM`–`IS10_UTBET_TOM`
- ukedagene i feriefeltene (`IS10_FERIE_FOM`–`IS10_FERIE_TOM` og `IS10_FERIE_FOM2`–`IS10_FERIE_TOM2`) som ligger før `IS10_UTBET_FOM` eller etter `IS10_UTBET_TOM`, til og med maksdatoen. Det kan for eksempel være planlagt ferie etter siste utbetaling
- ukedagene i tilbakeførte rader (type 7) i `IS_UTBETALING_15` med årsakskode i `IS15_AARSAK_FORSKYV`, som ligger etter `IS10_UTBET_TOM`, til og med maksdatoen. Dette gjelder svært få perioder

Ukedager i feriefeltene innenfor utbetalingsperioden skal ikke telles. En dag som både er utbetalt og ligger i et feriefelt, regnes som utbetalt. Når ferieradene (type 9) og `IS10_FERIEDAGER_PERIODE` er uenige, er det oftest `IS10_FERIEDAGER_PERIODE` som stemmer.

Personer mellom 67 og 70 år har kvote 60. Når 70-årsdagen kommer før dagen regelen gir, er `IS10_MAX` dagen før personen fyller 70, også når det er en lørdag eller søndag (folketrygdloven §§ 8-3 og 8-51). Det gjaldt 18 av de 19 periodene med kvote 60 som ikke traff regelen.

Regelen gjelder både når `IS10_TIDSYK_KODE` er `M` og `T`.

### Hvor godt regelen treffer

| | Sykmeldingsperioder fra 2015 og senere | Andel |
|---|---|---|
| Treffer `IS10_MAX` nøyaktig | 92 223 av 92 517 | 99,68 % |
| Treffer ikke | 294 | 0,32 % |
| – med `IS10_AARSAK_FORSKYV` utfylt | 246 | 84 % av dem som ikke treffer |
| – uten `IS10_AARSAK_FORSKYV` | 48 | 16 % av dem som ikke treffer |

Uten ferie treffer regelen 88,1 %. (R)

Regelen bommer i rundt 2,7 % av periodene med `IS10_AARSAK_FORSKYV` utfylt, og i rundt 0,06 % av periodene uten. Avvikene er spredt fra rundt −20 til +20 ukedager, og ofte hele uker. (R)

Vi vet ikke hva som skyver maksdatoen i periodene som ikke treffer. Vi har sjekket disse kildene uten å finne det (R):

- Ferierader (type 9) i stedet for `IS10_FERIEDAGER_PERIODE`
- Rader uten grad og rader med årsakskode innenfor utbetalingsperioden
- Ukedager i utbetalingsperioden uten utbetalingsrad. Periodene med årsakskode som ikke treffer, har ingen slike hull
- `IS10_FERIEDAGER_PLANLAGT`, oppholds- og sanksjonsrader og reduksjoner i `IS_DIVERSE_11`. Bare noen få perioder har dem
- Rundt 35 andre kolonner i `IS_PERIODE_10`. Ingen verdi gjør at regelen bommer i mer enn rundt 4 % av periodene med verdien. Vi har altså ikke funnet noe felt som viser at maksdatoen er endret for hånd

### Årsak til forskyvning (`IS10_AARSAK_FORSKYV`)

Ifølge feltdefinisjonen er `IS10_AARSAK_FORSKYV` årsaken til forskyvning av foreldrepenger: «ferie er en årsak – det er flere». Feltet kom i 2006. `IS10_AARSAK_FORSKYV2` og `IS15_AARSAK_FORSKYV` kom i 2015 og gjelder bare foreldrepenger. Kodene er ikke forklart. (C)

I replikaen er feltene likevel utfylt for sykepenger, og da bare med `00`. Ingen kode i navikt på GitHub leser feltene. `IS10_AARSAK_FORSKYV` er utfylt for rundt 9,5 % av periodene. Over 97 % av periodene med feltet utfylt treffer regelen, så feltet er ikke et merke for at maksdatoen er endret for hånd. (R)

### Brukte dager (`IS10_TIDSYK`)

`IS10_TIDSYK` er en løpende sum over personens sykmeldingsperioder:

> `IS10_TIDSYK` = forrige periodes `IS10_TIDSYK` + ukedagene i forrige periodes `IS10_UTBET_FOM`–`IS10_UTBET_TOM` − forrige periodes `IS10_FERIEDAGER_PERIODE`

- Summen begynner på 0 igjen når det har gått minst 26 uker (182 dager) uten utbetaling, altså ved ny rett.
- Perioder med `H` i `IS10_FRISK` regnes med, også når de ikke har rader i `IS_UTBETALING_15`.
- Treårsregelen er ikke testet.

Fra 2020 tar `IS10_TIDSYK` også med brukte dager som ikke finnes som perioder eller utbetalinger i replikaen. Vi talte perioder med `IS10_TIDSYK` over 0 uten noen periode i Infotrygd de 26 ukene før. I 2016–2019 gjaldt det rundt 0,1 % av periodene. Andelen økte til 5,6 % i 2021, 11 % i 2024 og 18 % i 2026. Tidspunktet og omfanget passer med at dette er dager med sykepenger fra Spleis. Vi har ikke koblet det direkte til vedtak i Spleis. Vedtak fra Spleis finnes ikke som egne rader i `IS_PERIODE_10`, `IS_UTBETALING_15` eller `T_VEDTAK`. (R)

Dagene ser ut til å bli lagt inn for hånd. Nesten alle disse periodene har `IS10_TIDSYK_KODE` = `T`, som betyr at kontoret har satt `IS10_TIDSYK` manuelt (C). I et utvalg på rundt 5 % av personene gjaldt det 7 134 av 7 190 perioder fra 2020 (99 %). Andelen perioder med `T` økte fra 2,2 % i 2016–2019 til 15,9 % fra 2020. En del av periodene er sist endret av brukeren `AUTO`, men `IS10_BRUKERID` viser hvem som sist endret perioden, ikke hvem som satte `IS10_TIDSYK`. (R)

Regelen treffer 2 111 av 2 329 perioder med `IS10_TIDSYK_KODE` = `M` som starter i 2016–2019 og kommer mindre enn 26 uker etter forrige periode (90,6 %). Feriefeltene gir ingen flere treff enn `IS10_FERIEDAGER_PERIODE` alene. (R)

Vi har sett enkeltsaker der summen ikke stemmer. Da stemmer heller ikke maksdatoen med det utbetalingene skulle tilsi (R):

- Enkeltdager med utbetaling kommer aldri med i summen.
- Summen begynner på 0 igjen uten 26 ukers opphold.
- Med `IS10_TIDSYK_KODE` = `T` kan tallet være helt annerledes enn summen, for eksempel 7 der summen var 32.

### Eksempel: Regn ut maksdatoen for én person

Spørringen regner ut maksdatoen etter [regelen](#regelen) og viser den ved siden av `IS10_MAX`, én rad per sykmeldingsperiode. Den bruker de lagrede verdiene i `IS10_ANT_STOENADSDAGER` og `IS10_TIDSYK`. `:fnr` er fødselsnummeret på vanlig form (`DDMMÅÅ` + personnummer), som i [eksempelet for kvoten](#eksempel-regn-ut-kvoten-for-én-person).

Ferie og tilbakeførte rader etter `IS10_UTBET_TOM` skal bare telles til og med maksdatoen. Derfor teller spørringen ukedagene fra `IS10_UTBET_FOM` én og én og hopper over disse dagene. Ferie før `IS10_UTBET_FOM` legges til *n*. `ferie_etter` er antall dager spørringen hoppet over. `avvik_ukedager` er antall ukedager fra beregnet maksdato til `IS10_MAX`.

```sql
WITH param AS (
    SELECT SUBSTR(:fnr, 5, 2) || SUBSTR(:fnr, 3, 2) || SUBSTR(:fnr, 1, 2) || SUBSTR(:fnr, 7, 5) AS f_nr
    FROM dual
),
perioder AS (
    SELECT
        p.ROWID AS rid,
        p.F_NR,
        p.IS10_ARBUFOER_SEQ,
        p.IS10_ARBUFOER,
        p.IS10_UTBET_FOM,
        p.IS10_UTBET_TOM,
        p.IS10_FRISK,
        p.IS10_AARSAK_FORSKYV,
        p.IS10_MAX,
        p.IS10_ANT_STOENADSDAGER AS kvote,
        NVL(p.IS10_TIDSYK, 0) AS tidsyk,
        NVL(p.IS10_FERIEDAGER_PERIODE, 0) AS feriedager_periode,
        TO_DATE(TO_CHAR(p.IS10_UTBET_FOM) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS utbet_fom,
        TO_DATE(TO_CHAR(p.IS10_UTBET_TOM) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS utbet_tom,
        TO_DATE(TO_CHAR(p.IS10_FERIE_FOM) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS ferie_fom,
        TO_DATE(TO_CHAR(p.IS10_FERIE_TOM) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS ferie_tom,
        TO_DATE(TO_CHAR(p.IS10_FERIE_FOM2) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS ferie_fom2,
        TO_DATE(TO_CHAR(p.IS10_FERIE_TOM2) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS ferie_tom2,
        TO_DATE(TO_CHAR(p.IS10_MAX) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS lagret_max,
        TO_DATE(
            CASE
                WHEN TO_NUMBER(SUBSTR(p.F_NR, 7, 3)) >= 500 AND TO_NUMBER(SUBSTR(p.F_NR, 1, 2)) < 40 THEN '20'
                ELSE '19'
            END
            || SUBSTR(p.F_NR, 1, 2)
            || LPAD(MOD(TO_NUMBER(SUBSTR(p.F_NR, 3, 2)), 40), 2, '0')
            || LPAD(MOD(TO_NUMBER(SUBSTR(p.F_NR, 5, 2)), 40), 2, '0')
            DEFAULT NULL ON CONVERSION ERROR,
            'YYYYMMDD'
        ) AS foedselsdato
    FROM INFOTRYGD_SPQ.IS_PERIODE_10 p
    JOIN param ON p.F_NR = param.f_nr
    WHERE p.IS10_STOENADS_TYPE = '  '
),
forskyvning AS (
    SELECT
        u.F_NR,
        u.IS10_ARBUFOER_SEQ,
        TO_DATE(TO_CHAR(u.IS15_UTBETFOM) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS fom,
        TO_DATE(TO_CHAR(u.IS15_UTBETTOM) DEFAULT NULL ON CONVERSION ERROR, 'YYYYMMDD') AS tom
    FROM INFOTRYGD_SPQ.IS_UTBETALING_15 u
    JOIN param ON u.F_NR = param.f_nr
    WHERE u.IS15_TYPE = '7'
      AND TRIM(u.IS15_AARSAK_FORSKYV) IS NOT NULL
),
grunnlag AS (
    SELECT
        perioder.*,
        -- Ukedager i [a, b] = W(b) − W(a − 1), der W(d) = 5 * FLOOR((d − mandag) / 7) + LEAST(MOD(d − mandag, 7) + 1, 5)
        NVL(CASE WHEN ferie_fom < utbet_fom THEN
              (5 * FLOOR((LEAST(ferie_tom, utbet_fom - 1) - DATE '1900-01-01') / 7) + LEAST(MOD(LEAST(ferie_tom, utbet_fom - 1) - DATE '1900-01-01', 7) + 1, 5))
            - (5 * FLOOR((ferie_fom - 1 - DATE '1900-01-01') / 7) + LEAST(MOD(ferie_fom - 1 - DATE '1900-01-01', 7) + 1, 5))
        END, 0)
        + NVL(CASE WHEN ferie_fom2 < utbet_fom THEN
              (5 * FLOOR((LEAST(ferie_tom2, utbet_fom - 1) - DATE '1900-01-01') / 7) + LEAST(MOD(LEAST(ferie_tom2, utbet_fom - 1) - DATE '1900-01-01', 7) + 1, 5))
            - (5 * FLOOR((ferie_fom2 - 1 - DATE '1900-01-01') / 7) + LEAST(MOD(ferie_fom2 - 1 - DATE '1900-01-01', 7) + 1, 5))
        END, 0) AS ferie_foer
    FROM perioder
    WHERE utbet_fom IS NOT NULL
),
grunnlag_med_n AS (
    SELECT grunnlag.*, kvote - tidsyk + feriedager_periode + ferie_foer AS n
    FROM grunnlag
),
dager AS (
    SELECT LEVEL - 1 AS k FROM dual CONNECT BY LEVEL <= 1500
),
kalender AS (
    SELECT
        g.rid,
        g.n,
        g.utbet_fom + d.k AS dato,
        CASE
            WHEN g.utbet_fom + d.k > g.utbet_tom AND (
                   g.utbet_fom + d.k BETWEEN g.ferie_fom AND g.ferie_tom
                OR g.utbet_fom + d.k BETWEEN g.ferie_fom2 AND g.ferie_tom2
                OR EXISTS (
                    SELECT 1 FROM forskyvning f
                    WHERE f.F_NR = g.F_NR
                      AND f.IS10_ARBUFOER_SEQ = g.IS10_ARBUFOER_SEQ
                      AND g.utbet_fom + d.k BETWEEN f.fom AND f.tom
                )
            ) THEN 1
            ELSE 0
        END AS hoppet
    FROM grunnlag_med_n g
    CROSS JOIN dager d
    WHERE g.n > 0
      AND MOD(g.utbet_fom + d.k - DATE '1900-01-01', 7) < 5
),
talt AS (
    SELECT
        rid,
        n,
        dato,
        hoppet,
        SUM(1 - hoppet) OVER (PARTITION BY rid ORDER BY dato) AS nr,
        SUM(hoppet) OVER (PARTITION BY rid ORDER BY dato) AS hoppet_hittil
    FROM kalender
),
regel AS (
    SELECT rid, dato AS regel_max, hoppet_hittil AS ferie_etter
    FROM talt
    WHERE nr = n AND hoppet = 0
),
beregnet AS (
    SELECT
        g.*,
        r.ferie_etter,
        CASE
            WHEN g.kvote = 60 AND ADD_MONTHS(g.foedselsdato, 70 * 12) - 1 < r.regel_max
                THEN ADD_MONTHS(g.foedselsdato, 70 * 12) - 1
            ELSE r.regel_max
        END AS beregnet_dato
    FROM grunnlag_med_n g
    LEFT JOIN regel r ON r.rid = g.rid
)
SELECT
    IS10_ARBUFOER,
    IS10_UTBET_FOM,
    IS10_UTBET_TOM,
    IS10_FRISK,
    IS10_AARSAK_FORSKYV,
    kvote,
    tidsyk,
    feriedager_periode,
    ferie_foer,
    ferie_etter,
    n,
    TO_NUMBER(TO_CHAR(beregnet_dato, 'YYYYMMDD')) AS beregnet_max,
    IS10_MAX,
    CASE WHEN beregnet_dato = lagret_max THEN 'LIK' ELSE 'ULIK' END AS treff,
    (5 * FLOOR((lagret_max - DATE '1900-01-01') / 7) + LEAST(MOD(lagret_max - DATE '1900-01-01', 7) + 1, 5))
  - (5 * FLOOR((beregnet_dato - DATE '1900-01-01') / 7) + LEAST(MOD(beregnet_dato - DATE '1900-01-01', 7) + 1, 5)) AS avvik_ukedager
FROM beregnet
ORDER BY IS10_ARBUFOER DESC, IS10_UTBET_FOM DESC
```

### Det Sparkel ikke tar med

Sparkel leser ikke `IS10_TIDSYK`, `IS10_ANT_STOENADSDAGER` eller `IS10_FERIEDAGER_PERIODE`, og hopper over perioder med `H` i `IS10_FRISK`. Den som teller brukte dager ut fra periodene fra Sparkel, får derfor ikke med dagene i perioder med `H`, og kan få en senere maksdato enn Infotrygd. Dagene fra Spleis som Infotrygd har talt med i `IS10_TIDSYK`, finnes heller ikke i periodene fra Sparkel.

`H` betyr historikk (C). Perioder med `H` er ikke dager fra Spleis. Antallet med utbetalingsdatoer var stabilt på rundt 3 000 i året i utvalget fram til 2018, og har falt siden 2019. (R)

## Andre tabeller

Ikke dokumentert ennå, utenom det som står her.

| Tabell | Det vi vet |
|---|---|
| `IF_FKONTO_12` | |
| `IF_FORSIKRING_01` | |
| `IF_SMAABEDR_AVREGN_22` | |
| `IF_SMAABEDRIFT_20` | |
| `IF_VEDFRIVT_10` | |
| `IP_MERKNAD_20` | |
| `IP_PERSONKORT_90` | |
| `IS_DIVERSE_11` | |
| `IS_INNTEKT_13` | Inntektene i sykmeldingsperioden, per arbeidsgiver. `IS13_LOENN` er inntekten per periode, og `IS13_PERIODE` er perioden: `D` daglig, `U` ukentlig, `F` 14-daglig, `M` månedlig og `Å` årlig (I, S) |
| `IS_PERSON_01` | |
| `IS_TEKST_14` | |
| `KT_KODETEKST_01` | Tekster for koder i Infotrygd, gruppert i `KT1_TEKSTTYPE`, for eksempel ytelser, land, tiltak og saksstatuser. Har ikke kodene i `IS_UTBETALING_15`, som periodetype og oppgjørstype. Tekstene for dem ligger i Infotrygd-programmene (I, R) |
| `LS_LEGE_01` | |
| `LS_SYKEMELDING_10` | |
| `SA_HENDELSE_20` | |
| `SA_SAK_10` | |
| `SA_STATUS_15` | |
| `T_BELOPSTYPE` | Kodeverk |
| `T_BEREGNINGSTYPE` | Kodeverk |
| `T_BESLUT` | |
| `T_DELYTELSE` | Trolig linjene i oppdraget, med `LINJE_ID`. Sykepenger har `TYPE_DELYTELSE = 'SP'` og `TYPE_SATS = 'D'`, og da er `BELOP` dagsatsen. En linje kan dekke flere utbetalingsrader i `IS_UTBETALING_15`. Sparkel bruker tabellen til feriepenger (R, S) |
| `T_DELYTELSE_LOGG` | |
| `T_DELYTELSE_SP_FA_BS` | Tilleggsopplysninger til `T_DELYTELSE`, for eksempel grad og organisasjonsnummer (S) |
| `T_DELYTELSESTYPE` | Kodeverk |
| `T_KJOREPLAN_AVST` | |
| `T_KLASSEKODE_FERIEPENGER` | Kodeverk |
| `T_KLASSEKODE_MANUELL` | Kodeverk |
| `T_LOGG_AVVIK` | |
| `T_LOPENR_FNR` | Kobler `PERSON_LOPENR` til fødselsnummeret (`PERSONNR`, vanlig form) (S, R) |
| `T_MAP_DELYTELSE` | |
| `T_OMREGNING` | |
| `T_STONAD` | Stønadene til en person, med `KODE_RUTINE`, for eksempel `SP` og `SR` for sykepenger og `FY` for feriepenger (S, R) |
| `T_TEKSTU` | |
| `T_VEDTAK` | Vedtakene for en stønad (S) |
| `T_VEDTAK_SP_FA_BS` | |
