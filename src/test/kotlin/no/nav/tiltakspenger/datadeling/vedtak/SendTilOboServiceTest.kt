package no.nav.tiltakspenger.datadeling.vedtak

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import no.nav.tiltakspenger.datadeling.fakes.FakeOboYtelserProducer
import no.nav.tiltakspenger.datadeling.fakes.FakeVedtakRepo
import no.nav.tiltakspenger.datadeling.testdata.SakMother
import no.nav.tiltakspenger.datadeling.testdata.VedtakMother
import no.nav.tiltakspenger.libs.common.fixedClock
import no.nav.tiltakspenger.libs.common.nå
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

/**
 * Jobben som deler rammevedtak med OBO (veilarbportefolje).
 * Kjører hvert minutt i prod, så den skal ikke gjøre noe når det ikke er noe å dele.
 */
class SendTilOboServiceTest {

    private val sak = SakMother.sak()

    @Test
    fun `ingen vedtak a dele - sender ingenting`() {
        val markerte = mutableListOf<Pair<String, LocalDateTime>>()
        val vedtakRepo = object : VedtakRepo by FakeVedtakRepo() {
            override fun hentRammevedtakSomSkalDelesMedObo(limit: Int): List<TiltakspengeVedtakMedSak> = emptyList()
            override fun markerSendtTilObo(vedtakId: String, tidspunkt: LocalDateTime) {
                markerte.add(vedtakId to tidspunkt)
            }
        }
        val producer = FakeOboYtelserProducer()

        SendTilOboService(vedtakRepo, producer, fixedClock).send()

        producer.alle() shouldBe emptyList()
        markerte shouldBe emptyList()
    }

    @Test
    fun `har vedtak a dele - sender hvert vedtak og markerer det som delt`() {
        val førsteVedtak = VedtakMother.tiltakspengerVedtak(vedtakId = "vedtak-1", fnr = sak.fnr)
        val andreVedtak = VedtakMother.tiltakspengerVedtak(vedtakId = "vedtak-2", fnr = sak.fnr)
        val hendelser = mutableListOf<String>()
        val vedtakRepo = object : VedtakRepo by FakeVedtakRepo() {
            override fun hentRammevedtakSomSkalDelesMedObo(limit: Int): List<TiltakspengeVedtakMedSak> {
                hendelser.add("hent")
                return listOf(
                    TiltakspengeVedtakMedSak(sak = sak, vedtak = førsteVedtak),
                    TiltakspengeVedtakMedSak(sak = sak, vedtak = andreVedtak),
                )
            }

            override fun markerSendtTilObo(vedtakId: String, tidspunkt: LocalDateTime) {
                hendelser.add("marker:$vedtakId:$tidspunkt")
            }
        }
        val producer = object : OboYtelserProducer {
            override fun sendTilObo(fnr: Fnr, vedtakId: String) {
                hendelser.add("send:${fnr.verdi}:$vedtakId")
            }
        }

        SendTilOboService(vedtakRepo, producer, fixedClock).send()

        // Markeringen skal skje etter utsendingen, slik at et vedtak heller sendes to ganger enn null.
        hendelser shouldBe listOf(
            "hent",
            "send:${sak.fnr.verdi}:vedtak-1",
            "marker:vedtak-1:${nå(fixedClock)}",
            "send:${sak.fnr.verdi}:vedtak-2",
            "marker:vedtak-2:${nå(fixedClock)}",
        )
    }

    @Test
    fun `bruker fnr fra saken, ikke fra vedtaket`() {
        val vedtakMedAnnetFnr = VedtakMother.tiltakspengerVedtak(
            vedtakId = "vedtak-1",
            fnr = Fnr.fromString("12845678902"),
        )
        // Forutsetningen testen hviler på: vedtaket bærer et annet fnr enn saken.
        vedtakMedAnnetFnr.fnr shouldNotBe sak.fnr

        val vedtakRepo = object : VedtakRepo by FakeVedtakRepo() {
            override fun hentRammevedtakSomSkalDelesMedObo(limit: Int): List<TiltakspengeVedtakMedSak> = listOf(
                TiltakspengeVedtakMedSak(sak = sak, vedtak = vedtakMedAnnetFnr),
            )
        }
        val producer = FakeOboYtelserProducer()

        SendTilOboService(vedtakRepo, producer, fixedClock).send()

        producer.alle() shouldBe listOf(sak.fnr to "vedtak-1")
    }
}
