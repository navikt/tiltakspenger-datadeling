package no.nav.tiltakspenger.datadeling.testutils

import io.ktor.server.application.Application
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import no.nav.tiltakspenger.datadeling.infra.ktorSetup
import no.nav.tiltakspenger.libs.common.TikkendeKlokke
import no.nav.tiltakspenger.libs.common.fixedClockAt
import no.nav.tiltakspenger.libs.dato.mai
import no.nav.tiltakspenger.libs.ktor.common.oppstart.Readiness
import no.nav.tiltakspenger.libs.persistering.test.common.TestSessionFactory
import no.nav.tiltakspenger.libs.texas.client.TexasClientFake

fun withTestApplicationContextInMemory(
    additionalConfig: Application.() -> Unit = {},
    clock: TikkendeKlokke = TikkendeKlokke(fixedClockAt(1.mai(2025))),
    texasClient: TexasClientFake = TexasClientFake(clock),
    sessionFactory: TestSessionFactory = TestSessionFactory(),
    visSwagger: Boolean = false,
    testBlock: suspend ApplicationTestBuilder.(TestApplicationContextMedInMemoryDb) -> Unit,
) {
    with(
        TestApplicationContextMedInMemoryDb(
            clock = clock,
            texasClient = texasClient,
            sessionFactory = sessionFactory,
        ),
    ) {
        val tac = this
        testApplication {
            application {
                ktorSetup(tac, Readiness(), visSwagger = visSwagger)
                additionalConfig()
            }
            testBlock(this@with)
        }
    }
}
