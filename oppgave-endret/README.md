# sparkel-oppgave-endret

Forteller Spesialist når en oppgave i Gosys er opprettet eller endret for en person.

## Hva appen gjør

Appen leser oppgavehendelser fra Oppgave og publiserer `gosys_oppgave_endret` på rapiden for personer med oppgaver på tema sykepenger. Spesialist bruker meldingen til å sjekke på nytt om saken har åpne oppgaver i Gosys.

I prod leser appen hendelsene samlet én gang i døgnet, i et kort vindu om kvelden, og sender én melding per person. I dev leser den hele tiden.

## Integrasjoner

- **Mottar** oppgavehendelser fra topicen `oppgavehandtering.oppgavehendelse-v1` (`-q1-v1` i dev).
- **Sender** `gosys_oppgave_endret` på rapiden.
