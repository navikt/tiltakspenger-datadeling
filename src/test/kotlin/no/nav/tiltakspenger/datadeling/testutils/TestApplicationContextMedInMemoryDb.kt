package no.nav.tiltakspenger.datadeling.testutils

import io.micrometer.prometheusmetrics.PrometheusConfig
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry
import no.nav.tiltakspenger.datadeling.fakes.ArenaFakeClient
import no.nav.tiltakspenger.datadeling.fakes.FakeBehandlingRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeGodkjentMeldekortbehandlingRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeMeldeperiodeRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeOboYtelserProducer
import no.nav.tiltakspenger.datadeling.fakes.FakeSakRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeVedtakRepo
import no.nav.tiltakspenger.datadeling.infra.ApplicationContext
import no.nav.tiltakspenger.libs.auth.test.core.JwtGenerator
import no.nav.tiltakspenger.libs.common.TikkendeKlokke
import no.nav.tiltakspenger.libs.persistering.test.common.TestSessionFactory
import no.nav.tiltakspenger.libs.texas.client.TexasClientFake

class TestApplicationContextMedInMemoryDb(
    override val clock: TikkendeKlokke,
    override val texasClient: TexasClientFake,
    override val sessionFactory: TestSessionFactory = TestSessionFactory(),
    /**
     * Eget register per testkontekst.
     * Et prosessnavn kan bare registreres én gang per register, så to kontekster som delte register ville kollidert på den første jobben eller consumeren med samme navn.
     */
    meterRegistry: PrometheusMeterRegistry = PrometheusMeterRegistry(PrometheusConfig.DEFAULT),
) : ApplicationContext(
    clock = clock,
    meterRegistry = meterRegistry,
) {
    val jwtGenerator = JwtGenerator(clock = clock)
    override val behandlingRepo = FakeBehandlingRepo()
    override val vedtakRepo = FakeVedtakRepo()
    override val meldeperiodeRepo = FakeMeldeperiodeRepo()
    override val godkjentMeldekortbehandlingRepo = FakeGodkjentMeldekortbehandlingRepo()
    override val sakRepo = FakeSakRepo(
        vedtakRepo = vedtakRepo,
        behandlingRepo = behandlingRepo,
    )
    override val hentSakRepo = sakRepo
    override val arenaClient = ArenaFakeClient()

    /**
     * Jobben `send-til-obo` starter når testen reiser ServerReady, og produsenten i produksjonskonteksten ville bygget en ekte Kafka-produsent.
     * Faken er eksponert med sin egen type slik at en test kan lese hvilke vedtak jobben sendte.
     */
    override val oboYtelserProducer = FakeOboYtelserProducer()
}
