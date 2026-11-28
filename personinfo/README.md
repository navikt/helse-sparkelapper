# sparkel-personinfo

Henter personopplysninger fra PDL og forteller resten av sykepengeløsningen om viktige endringer på personen.

## Hva appen gjør

- Svarer på behov om personinfo (`HentPersoninfoV2`), identer (`HentIdenter`) og vergemål og fremtidsfullmakter (`Vergemål`). Spesialist bruker blant annet personinfo til visning i Speil.
- Lytter på personhendelser fra PDL (Leesah) og publiserer hendelser på rapiden når en person dør (`dødsmelding`), får endret adressebeskyttelse (`adressebeskyttelse_endret`) eller får nytt fødselsnummer (`ident_opphørt`).

## Integrasjoner

- **Mottar** behov fra rapiden og personhendelser fra topicen `pdl.leesah-v1`.
- **Henter** personopplysninger og identer fra PDL gjennom Speed.
- **Sender** løsninger og hendelser på rapiden. Spleis og Spesialist lytter på dem.

## Feil ved deserialisering av Personhendelse fra Leesah

Hva gjør jeg når tjenesten stopper og vi får warning i tjenestekall `Klarte ikke å deserialisere Personhendelse-melding fra Leesah*`?

Du kan gjenskap feilen med `Base64='<melding>'` meldingen fra logglinjen og kjøre den tilsvarende testen `klarer å parse personhendelsedokument fra leesah (base64)` i `PersonhendelseAvroDeserializer`

## Hvordan oppdaterer jeg skjemaet til en ny versjon?

Legg til nyeste skjema i resources. Dette finner du i attributten `schema` på responsen på linken under.

Man kan hente skjema på flere måter, her er tre:
1. Bruk skriptet `hent_pdl_leesah_schema.sh`, se videre instruksjoner i fila
2. Fra lokal maskin med naisdevice tilkoblet:
   1. Stjel URL og credentials fra en aiven-secret
   2. Kjør kommando:
      - `curl -v -u <serviceUser>:<password> https://nav-dev-kafka-nav-dev.aivencloud.com:26487/subjects/pdl.leesah-v1-value/versions/7 | jq -r '.schema'`
3. `exec` inn i en pod som har shell (altså ikke distroless) og bruker kafka, og kjør:
   - `curl -u $KAFKA_SCHEMA_REGISTRY_USER:$KAFKA_SCHEMA_REGISTRY_PASSWORD $KAFKA_SCHEMA_REGISTRY/subjects/pdl.leesah-v1-value/versions/<versjon>`

Behold de to siste versjonene av skjemaet og endre i `PersonhendelseAvroDeserializer`
