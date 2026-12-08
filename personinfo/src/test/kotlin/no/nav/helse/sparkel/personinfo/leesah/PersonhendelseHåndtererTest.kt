package no.nav.helse.sparkel.personinfo.leesah

import ch.qos.logback.classic.Logger
import ch.qos.logback.classic.spi.ILoggingEvent
import ch.qos.logback.core.read.ListAppender
import com.github.navikt.tbd_libs.rapids_and_rivers.asLocalDateTime
import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import com.github.navikt.tbd_libs.result_object.Result
import com.github.navikt.tbd_libs.result_object.error
import com.github.navikt.tbd_libs.result_object.ok
import com.github.navikt.tbd_libs.speed.HistoriskeIdenterResponse
import com.github.navikt.tbd_libs.speed.IdentResponse
import no.nav.helse.sparkel.personinfo.leesah.PersonhendelseFactory.adressebeskyttelse
import no.nav.helse.sparkel.personinfo.leesah.PersonhendelseFactory.dødsfall
import no.nav.helse.sparkel.personinfo.leesah.PersonhendelseFactory.folkeregisteridentifikator
import no.nav.helse.sparkel.personinfo.leesah.PersonhendelseFactory.navn
import no.nav.helse.sparkel.personinfo.leesah.PersonhendelseFactory.serialize
import no.nav.sykepenger.libs.testing.testdata.lagIdentitetsnummer
import org.apache.avro.generic.GenericRecord
import org.apache.kafka.clients.consumer.ConsumerRecord
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.slf4j.LoggerFactory
import java.time.Duration
import java.time.LocalDate
import java.util.UUID

class PersonhendelseHåndtererTest {
    private val FNR = lagIdentitetsnummer()
    private val AKTØRID = "1234567890123"
    private val testRapid = TestRapid()
    private var hentFødselsnummerOgAktørId: (String, String) -> Result<IdentResponse> = { ident, _ -> identResponse(ident, AKTØRID).ok() }
    private var hentHistoriskeFødselsnumre: (String, String) -> Result<HistoriskeIdenterResponse> = { _, _ -> HistoriskeIdenterResponse(emptyList()).ok() }
    private val håndterer =
        PersonhendelseHåndterer(
            rapidsConnection = testRapid,
            hentFødselsnummerOgAktørId = { ident, callId -> hentFødselsnummerOgAktørId(ident, callId) },
            hentHistoriskeFødselsnumre = { ident, callId -> hentHistoriskeFødselsnumre(ident, callId) },
            cacheTimeout = Duration.ofMillis(500),
        )
    private val logCollector = ListAppender<ILoggingEvent>()

    init {
        (LoggerFactory.getLogger("tjenestekall") as Logger).addAppender(logCollector)
        logCollector.start()
    }

    @BeforeEach
    fun setUp() {
        logCollector.list.clear()
        testRapid.reset()
    }

    @Test
    fun `håndterer dødsfall`() {
        val dødsdato = LocalDate.of(2018, 1, 1)
        håndterer.håndter(lagRecord(dødsfall(FNR, dødsdato)))
        assertEquals(1, testRapid.inspektør.size)
        val melding = testRapid.inspektør.message(0)
        assertEquals(FNR, melding["fødselsnummer"].asString())
        assertEquals(AKTØRID, melding["aktørId"].asString())
        assertEquals("dødsmelding", melding["@event_name"].asString())
        assertEquals("$dødsdato", melding["dødsdato"].asString())
        assertDoesNotThrow(melding["@opprettet"]::asLocalDateTime)
        assertDoesNotThrow { UUID.fromString(melding["@id"].asString()) }
    }

    @Test
    fun `håndterer endring av ident`() {
        val nyttFnr = lagIdentitetsnummer()
        val nyAktørId = "2222222222222"
        hentFødselsnummerOgAktørId = { _, _ -> identResponse(nyttFnr, nyAktørId).ok() }

        håndterer.håndter(lagRecord(folkeregisteridentifikator(FNR)))
        assertEquals(1, testRapid.inspektør.size)
        val melding = testRapid.inspektør.message(0)
        assertEquals(FNR, melding["fødselsnummer"].asString())
        assertEquals(nyAktørId, melding["aktørId"].asString())
        assertEquals(nyttFnr, melding["nye_identer"].path("fødselsnummer").asString())
        assertEquals(nyAktørId, melding["nye_identer"].path("aktørId").asString())
        assertEquals("ident_opphørt", melding["@event_name"].asString())
        assertDoesNotThrow(melding["@opprettet"]::asLocalDateTime)
        assertDoesNotThrow { UUID.fromString(melding["@id"].asString()) }
    }

    @Test
    fun `logger kun informasjon om endring av adressebeskyttelse`() {
        håndterer.håndter(lagRecord(adressebeskyttelse(FNR, gradering = PersonhendelseOversetter.Gradering.FORTROLIG)))
        assertEquals(listOf("mottok endring på adressebeskyttelse"), logCollector.list.map(ILoggingEvent::getMessage))
        logCollector.list.forEach { assertNull(it.argumentArray) }
    }

    @Test
    fun `slår opp i pdl og legger adressebeskyttelse_endret på rapid`() {
        håndterer.håndter(lagRecord(adressebeskyttelse(FNR, gradering = PersonhendelseOversetter.Gradering.FORTROLIG)))
        assertEquals(1, testRapid.inspektør.size)
        val melding = testRapid.inspektør.message(0)
        assertEquals(FNR, melding["fødselsnummer"].asString())
        assertEquals(AKTØRID, melding["aktørId"].asString())
        assertEquals("adressebeskyttelse_endret", melding["@event_name"].asString())
        assertDoesNotThrow(melding["@opprettet"]::asLocalDateTime)
        assertDoesNotThrow { UUID.fromString(melding["@id"].asString()) }
    }

    @Test
    fun `klarer å lese en avro melding som er deserialisert`() {
        val dokument = adressebeskyttelse(FNR, PersonhendelseOversetter.Gradering.FORTROLIG)
        val deserialisertDokument = PersonhendelseAvroDeserializer().deserialize("leesah", serialize(dokument))

        håndterer.håndter(lagRecord(deserialisertDokument))
        assertEquals(1, testRapid.inspektør.size)
    }

    @Test
    fun `throttler meldinger fra PDL på samme ident som kommer inn tilnærmet samtidig`() {
        repeat(5) {
            håndterer.håndter(lagRecord(adressebeskyttelse(FNR, gradering = PersonhendelseOversetter.Gradering.FORTROLIG)))
        }
        assertEquals(1, testRapid.inspektør.size)
    }

    @Test
    fun `throttler ikke når cacheTimeout er utløpt`() {
        repeat(5) {
            håndterer.håndter(lagRecord(adressebeskyttelse(FNR, gradering = PersonhendelseOversetter.Gradering.FORTROLIG)))
        }
        Thread.sleep(600)
        håndterer.håndter(lagRecord(adressebeskyttelse(FNR, gradering = PersonhendelseOversetter.Gradering.FORTROLIG)))
        assertEquals(2, testRapid.inspektør.size)
    }

    /**
     * Vi regner med at vi ikke trenger å vite om adressebeskyttelse til personer uten fnr (eller dnr),
     * da disse uansett ikke kan opprette sak i Spleis.
     *
     * I fremtiden vil vi måtte støtte disse både i Spleis og i resten av stacken.
     */
    @Test
    fun `Foreløpig støtter vi ikke personer som ikke har fnr`() {
        hentFødselsnummerOgAktørId = { _, _ -> "Fant ikke identer".error() }
        håndterer.håndter(lagRecord(adressebeskyttelse(FNR, gradering = PersonhendelseOversetter.Gradering.FORTROLIG)))
        assertEquals(listOf("mottok endring på adressebeskyttelse", "Fikk feil ved pdl-oppslag på ident $FNR, ignorerer melding"), logCollector.list.map(ILoggingEvent::getMessage))
        assertEquals(0, testRapid.inspektør.size)
    }

    @Test
    fun `ignorerer opplysningstyper vi ikke håndterer`() {
        håndterer.håndter(lagRecord(navn(FNR, hendelseId = UUID.randomUUID())))

        assertEquals(0, testRapid.inspektør.size)
    }

    @Test
    fun `kaster feilen videre når PDL-oppslaget for en opphørt ident feiler`() {
        hentHistoriskeFødselsnumre = { _, _ -> "Noe gikk galt".error() }

        assertThrows<RuntimeException> { håndterer.håndter(lagRecord(folkeregisteridentifikator(FNR))) }
        assertEquals(0, testRapid.inspektør.size)
    }

    private fun lagRecord(personhendelse: GenericRecord) = ConsumerRecord("pdl.leesah-v1", 0, 0, byteArrayOf(), personhendelse)

    private fun identResponse(
        fødselsnummer: String,
        aktørId: String,
    ) = IdentResponse(
        fødselsnummer = fødselsnummer,
        aktørId = aktørId,
        npid = null,
        kilde = IdentResponse.KildeResponse.PDL,
    )
}
