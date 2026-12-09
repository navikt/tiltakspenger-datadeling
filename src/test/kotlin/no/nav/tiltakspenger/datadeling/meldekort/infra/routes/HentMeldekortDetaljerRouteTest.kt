package no.nav.tiltakspenger.datadeling.meldekort.infra.routes

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import no.nav.tiltakspenger.datadeling.Systembruker
import no.nav.tiltakspenger.datadeling.Systembrukerrolle
import no.nav.tiltakspenger.datadeling.Systembrukerroller
import no.nav.tiltakspenger.datadeling.meldekort.GodkjentMeldekortbehandling
import no.nav.tiltakspenger.datadeling.meldekort.HentMeldekortService
import no.nav.tiltakspenger.datadeling.testdata.MeldekortMother
import no.nav.tiltakspenger.datadeling.testdata.MeldeperiodeMother
import no.nav.tiltakspenger.datadeling.testdata.SakMother
import no.nav.tiltakspenger.datadeling.testutils.TestApplicationContext
import no.nav.tiltakspenger.datadeling.testutils.configureTestApplication
import no.nav.tiltakspenger.datadeling.testutils.leggTilSystembruker
import no.nav.tiltakspenger.datadeling.testutils.shouldBeCloseTo
import no.nav.tiltakspenger.datadeling.testutils.withMigratedDb
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import no.nav.tiltakspenger.libs.common.random
import no.nav.tiltakspenger.libs.httpklient.infra.kall.HttpMethod
import no.nav.tiltakspenger.libs.json.objectMapper
import no.nav.tiltakspenger.libs.ktor.test.common.ForventetBody
import no.nav.tiltakspenger.libs.ktor.test.common.ForventetRespons
import no.nav.tiltakspenger.libs.ktor.test.common.defaultRequestWithAssertions
import org.junit.jupiter.api.Test
import tools.jackson.module.kotlin.readValue
import java.time.LocalDate

class HentMeldekortDetaljerRouteTest {
    @Test
    fun `hent meldekort - har godkjent meldekort, ingen klar til utfylling - returnerer riktig respons`() {
        with(TestApplicationContext()) {
            withMigratedDb { testDataHelper ->
                val tac = this
                val sakRepo = testDataHelper.sakRepo
                val godkjentMeldekortRepo = testDataHelper.godkjentMeldekortRepo
                val meldeperiodeRepo = testDataHelper.meldeperiodeRepo
                val sak = SakMother.sak()
                sakRepo.lagre(sak)
                val meldeperiode = MeldeperiodeMother.meldeperiode(
                    sakId = sak.id,
                    periode = MeldeperiodeMother.periode(
                        fraSisteMandagFor = LocalDate.now(clock).minusDays(14),
                        tilSisteSondagEtter = null,
                    ),
                )
                meldeperiodeRepo.lagre(listOf(meldeperiode))
                val godkjentMeldekort = MeldekortMother.godkjentMeldekort(meldeperiode)
                godkjentMeldekortRepo.lagre(godkjentMeldekort)
                val hentMeldekortService = HentMeldekortService(meldeperiodeRepo, clock)
                val token = getGyldigToken()
                testApplication {
                    configureTestApplication(
                        hentMeldekortService = hentMeldekortService,
                        texasClient = tac.texasClient,
                    )
                    defaultRequestWithAssertions(
                        HttpMethod.POST,
                        "/meldekort/detaljer",
                        jwt = token,
                        forventet = ForventetRespons(
                            status = 200,
                            contentType = "application/json",
                        ),
                        body =
                        """
                        {
                            "ident": "${sak.fnr.verdi}",
                            "fom": "2023-01-01",
                            "tom": null
                        }
                        """.trimIndent(),
                    )
                        .apply {
                            val response = objectMapper.readValue<MeldekortResponse>(body)
                            response.meldekortKlareTilUtfylling shouldBe emptyList()
                            response.godkjenteMeldekort.size shouldBe 1
                            val godkjentMeldekortResponse = response.godkjenteMeldekort.first()
                            sammenlignGodkjentMeldekortDTO(godkjentMeldekortResponse, godkjentMeldekort)
                        }
                }
            }
        }
    }

    @Test
    fun `hent meldekort - har meldekort klart til utfylling, ingen godkjente - returnerer riktig respons`() {
        with(TestApplicationContext()) {
            withMigratedDb { testDataHelper ->
                val tac = this
                val sakRepo = testDataHelper.sakRepo
                val meldeperiodeRepo = testDataHelper.meldeperiodeRepo
                val sak = SakMother.sak()
                sakRepo.lagre(sak)
                val meldeperiode = MeldeperiodeMother.meldeperiode(
                    sakId = sak.id,
                    periode = MeldeperiodeMother.periode(
                        fraSisteMandagFor = LocalDate.now(clock).minusDays(14),
                        tilSisteSondagEtter = null,
                    ),
                )

                meldeperiodeRepo.lagre(listOf(meldeperiode))

                val hentMeldekortService = HentMeldekortService(meldeperiodeRepo, clock)
                val token = getGyldigToken()
                testApplication {
                    configureTestApplication(
                        hentMeldekortService = hentMeldekortService,
                        texasClient = tac.texasClient,
                    )
                    defaultRequestWithAssertions(
                        HttpMethod.POST,
                        "/meldekort/detaljer",
                        jwt = token,
                        forventet = ForventetRespons(
                            status = 200,
                            contentType = "application/json",
                        ),
                        body =
                        """
                        {
                            "ident": "${sak.fnr.verdi}",
                            "fom": "2023-01-01",
                            "tom": null
                        }
                        """.trimIndent(),
                    )
                        .apply {
                            val response = objectMapper.readValue<MeldekortResponse>(body)
                            response.meldekortKlareTilUtfylling.size shouldBe 1
                            val meldekortKlartTilUtfylling = response.meldekortKlareTilUtfylling.first()
                            meldekortKlartTilUtfylling.id shouldBe meldeperiode.id.toString()
                            meldekortKlartTilUtfylling.fraOgMed shouldBe meldeperiode.fraOgMed
                            meldekortKlartTilUtfylling.tilOgMed shouldBe meldeperiode.tilOgMed
                            meldekortKlartTilUtfylling.girRett shouldBe meldeperiode.girRett
                            meldekortKlartTilUtfylling.kanFyllesUtFraOgMed shouldBe meldeperiode.tilOgMed.minusDays(2)
                            response.godkjenteMeldekort shouldBe emptyList()
                        }
                }
            }
        }
    }

    @Test
    fun `hent meldekort - har godkjent meldekort, et klar til utfylling, et fremtidig - returnerer riktig respons`() {
        with(TestApplicationContext()) {
            withMigratedDb { testDataHelper ->
                val tac = this
                val sakRepo = testDataHelper.sakRepo
                val godkjentMeldekortRepo = testDataHelper.godkjentMeldekortRepo
                val meldeperiodeRepo = testDataHelper.meldeperiodeRepo
                val sak = SakMother.sak()
                sakRepo.lagre(sak)
                val meldeperiode1 = MeldeperiodeMother.meldeperiode(
                    sakId = sak.id,
                    periode = MeldeperiodeMother.periode(
                        fraSisteMandagFor = LocalDate.now(clock).minusDays(28),
                        tilSisteSondagEtter = null,
                    ),
                )
                meldeperiodeRepo.lagre(listOf(meldeperiode1))
                val godkjentMeldekort = MeldekortMother.godkjentMeldekort(meldeperiode1)
                godkjentMeldekortRepo.lagre(godkjentMeldekort)
                val meldeperiode2 = MeldeperiodeMother.meldeperiode(
                    sakId = sak.id,
                    periode = MeldeperiodeMother.periode(
                        fraSisteMandagFor = LocalDate.now(clock).minusDays(14),
                        tilSisteSondagEtter = null,
                    ),
                )
                meldeperiodeRepo.lagre(listOf(meldeperiode2))
                val meldeperiode3 = MeldeperiodeMother.meldeperiode(
                    sakId = sak.id,
                    periode = MeldeperiodeMother.periode(
                        fraSisteMandagFor = LocalDate.now(clock),
                        tilSisteSondagEtter = null,
                    ),
                )
                meldeperiodeRepo.lagre(listOf(meldeperiode3))
                val hentMeldekortService = HentMeldekortService(meldeperiodeRepo, clock)
                val token = getGyldigToken()
                testApplication {
                    configureTestApplication(
                        hentMeldekortService = hentMeldekortService,
                        texasClient = tac.texasClient,
                    )
                    defaultRequestWithAssertions(
                        HttpMethod.POST,
                        "/meldekort/detaljer",
                        jwt = token,
                        forventet = ForventetRespons(
                            status = 200,
                            contentType = "application/json",
                        ),
                        body =
                        """
                        {
                            "ident": "${sak.fnr.verdi}",
                            "fom": "2023-01-01",
                            "tom": null
                        }
                        """.trimIndent(),
                    )
                        .apply {
                            val response = objectMapper.readValue<MeldekortResponse>(body)
                            response.meldekortKlareTilUtfylling.size shouldBe 1
                            val meldekortKlartTilUtfylling = response.meldekortKlareTilUtfylling.first()
                            meldekortKlartTilUtfylling.id shouldBe meldeperiode2.id.toString()
                            meldekortKlartTilUtfylling.fraOgMed shouldBe meldeperiode2.fraOgMed
                            meldekortKlartTilUtfylling.tilOgMed shouldBe meldeperiode2.tilOgMed
                            meldekortKlartTilUtfylling.girRett shouldBe meldeperiode2.girRett
                            meldekortKlartTilUtfylling.kanFyllesUtFraOgMed shouldBe meldeperiode2.tilOgMed.minusDays(2)
                            response.godkjenteMeldekort.size shouldBe 1
                            val godkjentMeldekortResponse = response.godkjenteMeldekort.first()
                            sammenlignGodkjentMeldekortDTO(godkjentMeldekortResponse, godkjentMeldekort)
                        }
                }
            }
        }
    }

    @Test
    fun `hent meldekort - har ingen meldekort - returnerer riktig respons`() {
        with(TestApplicationContext()) {
            withMigratedDb { testDataHelper ->
                val tac = this
                val fnr = Fnr.random()
                val meldeperiodeRepo = testDataHelper.meldeperiodeRepo
                val hentMeldekortService = HentMeldekortService(meldeperiodeRepo, clock)
                val token = getGyldigToken()
                testApplication {
                    configureTestApplication(
                        hentMeldekortService = hentMeldekortService,
                        texasClient = tac.texasClient,
                    )
                    defaultRequestWithAssertions(
                        HttpMethod.POST,
                        "/meldekort/detaljer",
                        jwt = token,
                        forventet = ForventetRespons(
                            status = 200,
                            body = ForventetBody.Json(
                                """
                                        {
                                          "meldekortKlareTilUtfylling": [],
                                          "godkjenteMeldekort": []
                                        }
                                """.trimIndent(),
                            ),
                            contentType = "application/json",
                        ),
                        body =
                        """
                        {
                            "ident": "${fnr.verdi}",
                            "fom": "2023-01-01",
                            "tom": "2024-12-31"
                        }
                        """.trimIndent(),
                    )
                }
            }
        }
    }

    @Test
    fun `post med ugyldig token skal gi 401`() {
        with(TestApplicationContext()) {
            val tac = this
            testApplication {
                configureTestApplication(texasClient = tac.texasClient)
                val response = client.post("/meldekort/detaljer") {
                    header("Authorization", "Bearer tulletoken")
                    header("Content-Type", "application/json")
                    setBody(
                        """
                        {
                            "ident": "12845678910",
                            "fom": "2023-01-01",
                            "tom": "2024-12-31"
                        }
                        """.trimIndent(),
                    )
                }
                response.status shouldBe HttpStatusCode.Unauthorized
            }
        }
    }

    private fun sammenlignGodkjentMeldekortDTO(
        actual: MeldekortResponse.GodkjentMeldekortDTO,
        expected: GodkjentMeldekortbehandling,
    ) {
        val forventetPeriode = expected.meldeperioder.single { it.kjedeId == actual.kjedeId }
        actual.meldekortbehandlingId shouldBe expected.meldekortbehandlingId.toString()
        actual.kjedeId shouldBe forventetPeriode.kjedeId
        actual.mottattTidspunkt shouldBeCloseTo forventetPeriode.mottattTidspunkt
        actual.vedtattTidspunkt shouldBeCloseTo expected.vedtattTidspunkt
        actual.behandletAutomatisk shouldBe expected.behandletAutomatisk
        actual.fraOgMed shouldBe forventetPeriode.fraOgMed
        actual.tilOgMed shouldBe forventetPeriode.tilOgMed
        actual.journalpostId shouldBe expected.journalpostId
        actual.totaltBelop shouldBe forventetPeriode.totaltBelop
        actual.meldekortdager.size shouldBe forventetPeriode.meldekortdager.size
        actual.opprettet shouldBeCloseTo expected.opprettet
        actual.sistEndret shouldBeCloseTo expected.sistEndret

        if (forventetPeriode.korrigert) {
            actual.status shouldBe MeldekortResponse.GodkjentMeldekortDTO.GodkjentMeldekortStatus.KORRIGERING
            actual.korrigering shouldNotBe null
            actual.korrigering?.totalDifferanse shouldBe forventetPeriode.totalDifferanse
        } else {
            actual.status shouldBe MeldekortResponse.GodkjentMeldekortDTO.GodkjentMeldekortStatus.SENDT_TIL_UTBETALING
            actual.korrigering shouldBe null
        }
    }

    @Test
    fun `ugyldig ident - svarer 400 med feilmelding`() {
        with(TestApplicationContext()) {
            val tac = this
            val token = getGyldigToken()
            testApplication {
                configureTestApplication(texasClient = tac.texasClient)
                defaultRequestWithAssertions(
                    HttpMethod.POST,
                    "/meldekort/detaljer",
                    jwt = token,
                    forventet = ForventetRespons(
                        status = 400,
                        body = ForventetBody.Json("""{"feilmelding": "Ugyldig ident. Må bestå av 11 siffer."}"""),
                        contentType = "application/json",
                    ),
                    body = """{"ident": "ugyldig", "fom": "2024-01-01", "tom": "2024-01-31"}""",
                )
            }
        }
    }

    private fun TestApplicationContext.getGyldigToken(): String {
        val systembruker = Systembruker(
            roller = Systembrukerroller(listOf(Systembrukerrolle.LES_MELDEKORT)),
            klientnavn = "klientnavn",
            klientId = "id",
        )
        val token = this.jwtGenerator.createJwtForSystembruker(roles = listOf("les-meldekort"))
        texasClient.leggTilSystembruker(token, systembruker)
        return token
    }
}
