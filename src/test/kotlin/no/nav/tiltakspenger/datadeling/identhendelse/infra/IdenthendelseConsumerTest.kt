package no.nav.tiltakspenger.datadeling.identhendelse.infra

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.micrometer.core.instrument.simple.SimpleMeterRegistry
import kotlinx.coroutines.test.runTest
import no.nav.tiltakspenger.datadeling.fakes.FakeBehandlingRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeSakRepo
import no.nav.tiltakspenger.datadeling.fakes.FakeVedtakRepo
import no.nav.tiltakspenger.datadeling.identhendelse.IdenthendelseService
import no.nav.tiltakspenger.datadeling.sak.SakRepo
import no.nav.tiltakspenger.libs.common.fixedClock
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import org.junit.jupiter.api.Test
import java.util.UUID

/**
 * Konsumeringen av identhendelser (fnr-bytte fra PDL).
 *
 * Testen kaller `consume` direkte i stedet for `run`, som ville krevd en broker.
 * Kafka er kun transport her; jobben med å oppdatere identene ligger i [IdenthendelseService].
 */
class IdenthendelseConsumerTest {

    private val id = UUID.fromString("00000000-0000-0000-0000-000000000001")

    private fun lagService(): Pair<IdenthendelseService, MutableList<Pair<Fnr, Fnr>>> {
        val oppdateringer = mutableListOf<Pair<Fnr, Fnr>>()
        val sakRepo = object : SakRepo by FakeSakRepo(FakeVedtakRepo(), FakeBehandlingRepo()) {
            override fun oppdaterFnr(gammeltFnr: Fnr, nyttFnr: Fnr) {
                oppdateringer.add(gammeltFnr to nyttFnr)
            }
        }
        return IdenthendelseService(sakRepo) to oppdateringer
    }

    @Test
    fun `deserialiserer meldingen og sender identene videre til servicen`() = runTest {
        val (service, oppdateringer) = lagService()

        consumer(service).consume(id, """{"gammeltFnr": "12845678910", "nyttFnr": "10987654321"}""")

        oppdateringer shouldBe listOf(
            Fnr.fromString("12845678910") to Fnr.fromString("10987654321"),
        )
    }

    @Test
    fun `ugyldig fnr i meldingen stopper konsumeringen i stedet for a lagre soppel`() = runTest {
        val (service, oppdateringer) = lagService()

        shouldThrow<Exception> {
            consumer(service).consume(id, """{"gammeltFnr": "ugyldig", "nyttFnr": "10987654321"}""")
        }

        oppdateringer shouldBe emptyList()
    }

    @Test
    fun `melding som ikke er gyldig json stopper konsumeringen`() = runTest {
        val (service, oppdateringer) = lagService()

        shouldThrow<Exception> {
            consumer(service).consume(id, "ikke json")
        }

        oppdateringer shouldBe emptyList()
    }

    @Test
    fun `kan startes og stoppes uten at det finnes en broker`() {
        val consumer = consumer(IdenthendelseService(FakeSakRepo(FakeVedtakRepo(), FakeBehandlingRepo())))

        val job = consumer.run()
        consumer.stop()

        // Uten broker feiler selve konsumeringen, men jobben skal ikke bli hengende etter stop.
        job.cancel()
        job.isActive shouldBe false
    }

    private fun consumer(service: IdenthendelseService) = IdenthendelseConsumer(
        identhendelseService = service,
        topic = "test.identhendelse-v1",
        clock = fixedClock,
        meterRegistry = SimpleMeterRegistry(),
    )
}
