package no.nav.helse.sparkel.representasjon

import com.github.navikt.tbd_libs.azure.AzureToken
import com.github.navikt.tbd_libs.azure.AzureTokenProvider
import com.github.navikt.tbd_libs.rapids_and_rivers.test_support.TestRapid
import com.github.navikt.tbd_libs.result_object.Result
import com.github.tomakehurst.wiremock.WireMockServer
import com.github.tomakehurst.wiremock.client.WireMock.badRequest
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.equalTo
import com.github.tomakehurst.wiremock.client.WireMock.equalToJson
import com.github.tomakehurst.wiremock.client.WireMock.matching
import com.github.tomakehurst.wiremock.client.WireMock.okJson
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.serverError
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.core.WireMockConfiguration
import com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.jackson3.jackson
import no.nav.sykepenger.libs.testing.testdata.lagIdentitetsnummer
import org.intellij.lang.annotations.Language
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDateTime
import java.util.UUID

internal class HarFullmaktRiverTest {
    private val endepunkt = "/api/v2/internbruker/fullmakt/kan-representeres-av"
    private val fødselsnummer = lagIdentitetsnummer()

    private val reprApi = WireMockServer(WireMockConfiguration.options().dynamicPort()).apply { start() }

    private val tokenProvider =
        object : AzureTokenProvider {
            override fun bearerToken(scope: String) = Result.Ok(AzureToken("bearer token", LocalDateTime.now().plusHours(1)))

            override fun onBehalfOfToken(
                scope: String,
                token: String,
            ) = bearerToken(scope)
        }

    private val representasjonClient =
        RepresentasjonClient(
            baseUrl = "http://localhost:${reprApi.port()}",
            tokenClient = tokenProvider,
            httpClient = HttpClient { install(ContentNegotiation) { jackson() } },
            scope = "repr-scope",
        )

    private val rapid =
        TestRapid().apply {
            HarFullmaktRiver(rapidsConnection = this, representasjonClient = representasjonClient)
            RepresentasjonRiver(rapidsConnection = this, representasjonClient = representasjonClient)
        }

    @AfterEach
    fun stopp() {
        reprApi.stop()
    }

    @Test
    fun `har ikke fullmakt når repr-api ikke har noen fullmaktsforhold`() {
        reprApi.stubFor(post(endepunkt).willReturn(okJson("[]")))

        rapid.sendTestMessage(lagHarFullmaktBehov())

        assertEquals(1, rapid.inspektør.size)
        val løsning =
            rapid.inspektør
                .message(0)
                .path("@løsning")
                .path("HarFullmakt")
        assertEquals("""{"harFullmakt":false}""", løsning.toString())
    }

    @ParameterizedTest
    @ValueSource(strings = ["SYK", "SYM", "*"])
    fun `har fullmakt når et forhold gir leserett på sykepenger`(tema: String) {
        reprApi.stubFor(post(endepunkt).willReturn(okJson(lagFullmaktsforhold(leserettigheter = listOf("DAG", tema)))))

        rapid.sendTestMessage(lagHarFullmaktBehov())

        assertEquals(true, rapid.inspektør.harFullmakt())
    }

    @Test
    fun `har ikke fullmakt når forholdene bare gjelder andre temaer`() {
        reprApi.stubFor(post(endepunkt).willReturn(okJson(lagFullmaktsforhold(leserettigheter = listOf("DAG", "AAP")))))

        rapid.sendTestMessage(lagHarFullmaktBehov())

        assertEquals(false, rapid.inspektør.harFullmakt())
    }

    @Test
    fun `spør repr-api v2 om fullmakt for personen`() {
        reprApi.stubFor(post(endepunkt).willReturn(okJson("[]")))

        rapid.sendTestMessage(lagHarFullmaktBehov())

        reprApi.verify(
            1,
            postRequestedFor(urlEqualTo(endepunkt))
                .withRequestBody(equalToJson("""{"ident": "$fødselsnummer"}"""))
                .withHeader("Authorization", equalTo("Bearer bearer token"))
                .withHeader("Content-Type", containing("application/json"))
                .withHeader("Accept", containing("application/json"))
                .withHeader("Nav-Consumer-Id", equalTo("sparkel-representasjon"))
                .withHeader("no.nav.consumer.id", equalTo("sparkel-representasjon"))
                .withHeader("Nav-Call-Id", matching(".+"))
                .withHeader("no.nav.callid", matching(".+")),
        )
    }

    @Test
    fun `prøver på nytt når repr-api svarer med serverfeil`() {
        val scenario = "Serverfeil først, så ok"
        reprApi.stubFor(
            post(endepunkt)
                .inScenario(scenario)
                .whenScenarioStateIs(STARTED)
                .willReturn(serverError())
                .willSetStateTo("har feilet"),
        )
        reprApi.stubFor(
            post(endepunkt)
                .inScenario(scenario)
                .whenScenarioStateIs("har feilet")
                .willReturn(okJson(lagFullmaktsforhold(leserettigheter = listOf("SYK")))),
        )

        rapid.sendTestMessage(lagHarFullmaktBehov())

        assertEquals(true, rapid.inspektør.harFullmakt())
        reprApi.verify(2, postRequestedFor(urlEqualTo(endepunkt)))
    }

    @Test
    fun `besvarer ikke behovet når repr-api svarer med klientfeil`() {
        reprApi.stubFor(post(endepunkt).willReturn(badRequest()))

        assertThrows<ClientRequestException> { rapid.sendTestMessage(lagHarFullmaktBehov()) }

        assertEquals(0, rapid.inspektør.size)
        reprApi.verify(1, postRequestedFor(urlEqualTo(endepunkt)))
    }

    @Test
    fun `Fullmakt-behov besvares bare av den gamle riveren`() {
        reprApi.stubFor(post("/api/internbruker/fullmakt/fullmaktsgiver").willReturn(okJson("[]")))

        rapid.sendTestMessage(lagHarFullmaktBehov(behov = "Fullmakt"))

        assertEquals(1, rapid.inspektør.size)
        val løsning = rapid.inspektør.message(0).path("@løsning")
        assertEquals(listOf("Fullmakt"), løsning.propertyNames().toList())
        reprApi.verify(0, postRequestedFor(urlEqualTo(endepunkt)))
    }

    @Test
    fun `HarFullmakt-behov besvares bare av den nye riveren`() {
        reprApi.stubFor(post(endepunkt).willReturn(okJson("[]")))

        rapid.sendTestMessage(lagHarFullmaktBehov())

        assertEquals(1, rapid.inspektør.size)
        val løsning = rapid.inspektør.message(0).path("@løsning")
        assertEquals(listOf("HarFullmakt"), løsning.propertyNames().toList())
        reprApi.verify(0, postRequestedFor(urlEqualTo("/api/internbruker/fullmakt/fullmaktsgiver")))
    }

    private fun TestRapid.RapidInspector.harFullmakt() =
        message(0)
            .path("@løsning")
            .path("HarFullmakt")
            .path("harFullmakt")
            .asBoolean()

    @Language("JSON")
    private fun lagFullmaktsforhold(leserettigheter: List<String>) =
        """
        [
            {
                "fullmaktsgiver": "$fødselsnummer",
                "fullmektig": "${lagIdentitetsnummer()}",
                "leserettigheter": [${leserettigheter.joinToString { "\"$it\"" }}],
                "skriverettigheter": []
            }
        ]
        """.trimIndent()

    @Language("JSON")
    private fun lagHarFullmaktBehov(behov: String = "HarFullmakt") =
        """
        {
            "@event_name": "behov",
            "@behov": ["$behov"],
            "@id": "${UUID.randomUUID()}",
            "@opprettet": "2026-12-11T12:00:00",
            "fødselsnummer": "$fødselsnummer",
            "contextId": "${UUID.randomUUID()}",
            "hendelseId": "${UUID.randomUUID()}"
        }
        """.trimIndent()
}
