package no.nav.tiltakspenger.datadeling.sak.infra.routes

import io.kotest.matchers.shouldBe
import io.ktor.server.auth.authenticate
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import no.nav.tiltakspenger.datadeling.Systembruker
import no.nav.tiltakspenger.datadeling.Systembrukerrolle
import no.nav.tiltakspenger.datadeling.Systembrukerroller
import no.nav.tiltakspenger.datadeling.fakes.FakeBehandlingRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeSakRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeVedtakRepo
import no.nav.tiltakspenger.datadeling.infra.jacksonSerialization
import no.nav.tiltakspenger.datadeling.infra.setupAuthentication
import no.nav.tiltakspenger.datadeling.sak.MottaSakService
import no.nav.tiltakspenger.datadeling.sak.Sak
import no.nav.tiltakspenger.datadeling.sak.SakRepo
import no.nav.tiltakspenger.datadeling.testutils.TestApplicationContext
import no.nav.tiltakspenger.datadeling.testutils.leggTilSystembruker
import no.nav.tiltakspenger.libs.common.SakId
import no.nav.tiltakspenger.libs.common.Saksnummer
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import no.nav.tiltakspenger.libs.httpklient.infra.kall.HttpMethod
import no.nav.tiltakspenger.libs.ktor.test.common.ForventetBody
import no.nav.tiltakspenger.libs.ktor.test.common.ForventetRespons
import no.nav.tiltakspenger.libs.ktor.test.common.TestRespons
import no.nav.tiltakspenger.libs.ktor.test.common.defaultRequestWithAssertions
import no.nav.tiltakspenger.libs.texas.IdentityProvider
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/**
 * Route- og JSON-tester for `POST /sak`.
 * Sjekker status, content-type og payload-form for de fire utfallene rollesjekk + lagring kan ende i.
 */
class MottaSakRouteTest {

    private val gyldigBody = """
        {
            "id": "sak_01ARZ3NDEKTSV4RRFFQ69G5FAV",
            "fnr": "12845678910",
            "saksnummer": "202401011001",
            "opprettet": "2024-01-15T10:30:00"
        }
    """.trimIndent()

    private fun lagSakRepo(): Pair<SakRepo, MutableList<Sak>> {
        val lagrede = mutableListOf<Sak>()
        val repo = object : SakRepo by FakeSakRepo(FakeVedtakRepo(), FakeBehandlingRepo()) {
            override fun lagre(sak: Sak) {
                lagrede.add(sak)
            }
        }
        return repo to lagrede
    }

    @Test
    fun `motta sak - gyldig request - lagrer og svarer 200`() {
        with(TestApplicationContext()) {
            val tac = this
            val (sakRepo, lagrede) = lagSakRepo()

            val token = leggTilSystembruker(listOf(Systembrukerrolle.LAGRE_TILTAKSPENGER_HENDELSER))

            testApplication {
                konfigurerMottaSak(tac, sakRepo)
                postSak(token, gyldigBody, ForventetRespons(status = 200, body = ForventetBody.Tom))
            }

            lagrede.single() shouldBe Sak(
                id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                fnr = Fnr.fromString("12845678910"),
                saksnummer = Saksnummer("202401011001"),
                opprettet = LocalDateTime.parse("2024-01-15T10:30:00"),
            )
        }
    }

    @Test
    fun `motta sak - mangler rolle - svarer 403 med strukturert feilmelding`() {
        with(TestApplicationContext()) {
            val tac = this
            val (sakRepo, lagrede) = lagSakRepo()
            val token = leggTilSystembruker(listOf(Systembrukerrolle.LES_VEDTAK))

            testApplication {
                konfigurerMottaSak(tac, sakRepo)
                postSak(
                    token,
                    gyldigBody,
                    ForventetRespons(
                        status = 403,
                        body = ForventetBody.Json(
                            """
                            {
                              "melding": "Mangler rollen LAGRE_TILTAKSPENGER_HENDELSER. Har rollene: [LES_VEDTAK]",
                              "kode": "mangler_rolle"
                            }
                            """.trimIndent(),
                        ),
                        contentType = "application/json; charset=UTF-8",
                    ),
                )
            }

            lagrede shouldBe emptyList()
        }
    }

    @Test
    fun `motta sak - repo kaster - svarer 500 med strukturert feilmelding`() {
        with(TestApplicationContext()) {
            val tac = this
            val sakRepo = object : SakRepo by FakeSakRepo(FakeVedtakRepo(), FakeBehandlingRepo()) {
                override fun lagre(sak: Sak) = throw RuntimeException("databasen er nede")
            }

            val token = leggTilSystembruker(listOf(Systembrukerrolle.LAGRE_TILTAKSPENGER_HENDELSER))

            testApplication {
                konfigurerMottaSak(tac, sakRepo)
                postSak(
                    token,
                    gyldigBody,
                    ForventetRespons(
                        status = 500,
                        body = ForventetBody.Json(
                            """
                            {
                              "melding": "Sak kunne ikke lagres siden en ukjent feil oppstod",
                              "kode": "ukjent_feil"
                            }
                            """.trimIndent(),
                        ),
                        contentType = "application/json; charset=UTF-8",
                    ),
                )
            }
        }
    }

    @Test
    fun `motta sak - misformet json - svarer 400`() {
        with(TestApplicationContext()) {
            val tac = this
            val (sakRepo, lagrede) = lagSakRepo()
            val token = leggTilSystembruker(listOf(Systembrukerrolle.LAGRE_TILTAKSPENGER_HENDELSER))

            testApplication {
                konfigurerMottaSak(tac, sakRepo)
                postSak(token, """{"id":"bare-tull"}""", ForventetRespons(status = 400))
            }

            lagrede shouldBe emptyList()
        }
    }

    private fun TestApplicationContext.leggTilSystembruker(roller: List<Systembrukerrolle>): String {
        val rolleNavn = roller.map { rolle ->
            when (rolle) {
                Systembrukerrolle.LAGRE_TILTAKSPENGER_HENDELSER -> "lagre-tiltakspenger-hendelser"
                Systembrukerrolle.LES_VEDTAK -> "les-vedtak"
                Systembrukerrolle.LES_BEHANDLING -> "les-behandling"
                Systembrukerrolle.LES_MELDEKORT -> "les-meldekort"
            }
        }
        val systembruker = Systembruker(
            roller = Systembrukerroller(roller),
            klientnavn = "klientnavn",
            klientId = "id",
        )
        val token = jwtGenerator.createJwtForSystembruker(roles = rolleNavn)
        texasClient.leggTilSystembruker(token, systembruker)
        return token
    }

    private fun ApplicationTestBuilder.konfigurerMottaSak(
        tac: TestApplicationContext,
        sakRepo: SakRepo,
    ) {
        application {
            jacksonSerialization()
            setupAuthentication(tac.texasClient)
            routing {
                authenticate(IdentityProvider.AZUREAD.value) {
                    mottaSakRoute(mottaSakService = MottaSakService(sakRepo))
                }
            }
        }
    }

    private suspend fun ApplicationTestBuilder.postSak(
        token: String,
        body: String,
        forventet: ForventetRespons,
    ): TestRespons = defaultRequestWithAssertions(
        HttpMethod.POST,
        "sak",
        jwt = token,
        forventet = forventet,
        body = body,
    )
}
