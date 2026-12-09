package no.nav.tiltakspenger.datadeling.vedtak
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.runBlocking
import no.nav.tiltakspenger.datadeling.sak.Sak
import no.nav.tiltakspenger.datadeling.vedtak.HentVedtakDetaljerService
import no.nav.tiltakspenger.datadeling.vedtak.TiltakspengeVedtakMedSak
import no.nav.tiltakspenger.datadeling.vedtak.TiltakspengerVedtak
import no.nav.tiltakspenger.datadeling.vedtak.VedtakRepo
import no.nav.tiltakspenger.libs.common.SakId
import no.nav.tiltakspenger.libs.common.Saksnummer
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import no.nav.tiltakspenger.libs.dato.desember
import no.nav.tiltakspenger.libs.dato.februar
import no.nav.tiltakspenger.libs.dato.januar
import no.nav.tiltakspenger.libs.dato.mars
import no.nav.tiltakspenger.libs.periode.til
import org.junit.jupiter.api.Test
import java.time.LocalDateTime

class HentVedtakDetaljerServiceTest {
    private val periode2022 = 1.januar(2022) til 31.desember(2022)
    val ident = "01834567891"
    val fnr = Fnr.fromString(ident)

    @Test
    fun `hentVedtakDetaljer - enkelt innvilget vedtak`() {
        runBlocking {
            val expectedVedtakFraVedtak = listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = 1 til 31.januar(2022),
                        innvilgelsesperiode = 1 til 31.januar(2022),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "987654",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns expectedVedtakFraVedtak
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldContainExactlyInAnyOrder expectedVedtakFraVedtak
        }
    }

    @Test
    fun `hentVedtakDetaljer - to innvilgelser med hull`() {
        runBlocking {
            val expectedVedtakFraVedtak = listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = 1 til 31.januar(2022),
                        innvilgelsesperiode = 1 til 31.januar(2022),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "987654",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1 til 31.mars(2022)),
                        innvilgelsesperiode = 1 til 31.mars(2022),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "987654",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-03-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-03-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns expectedVedtakFraVedtak
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldContainExactlyInAnyOrder expectedVedtakFraVedtak
        }
    }

    @Test
    fun `hentVedtakDetaljer - innvilgelse til stans`() {
        runBlocking {
            val vedtaksliste = listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.januar(2022) til 31.mars(2022)),
                        innvilgelsesperiode = (1.januar(2022) til 31.mars(2022)),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "v1",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.februar(2022) til 31.mars(2022)),
                        innvilgelsesperiode = null,
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.STANS,
                        vedtakId = "v2",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2022-01-02T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2022-01-02T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = listOf(TiltakspengerVedtak.ValgtHjemmelHarIkkeRettighet.DELTAR_IKKE_PA_ARBEIDSMARKEDSTILTAK),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns vedtaksliste
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldBe listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.januar(2022) til 31.januar(2022)),
                        innvilgelsesperiode = (1.januar(2022) til 31.januar(2022)),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "v1",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
        }
    }

    @Test
    fun `hentVedtakDetaljer - stanser alle dager`() {
        runBlocking {
            val vedtaksliste = listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.januar(2022) til 31.mars(2022)),
                        innvilgelsesperiode = (1.januar(2022) til 31.mars(2022)),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "v1",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.januar(2022) til 31.mars(2022)),
                        innvilgelsesperiode = null,
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.STANS,
                        vedtakId = "v2",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2022-01-02T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2022-01-02T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = listOf(TiltakspengerVedtak.ValgtHjemmelHarIkkeRettighet.DELTAR_IKKE_PA_ARBEIDSMARKEDSTILTAK),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns vedtaksliste
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldBe emptyList()
        }
    }

    @Test
    fun `hentVedtakDetaljer - opphører midt i perioden`() {
        runBlocking {
            val vedtaksliste = listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.januar(2022) til 31.mars(2022)),
                        innvilgelsesperiode = (1.januar(2022) til 31.mars(2022)),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "v1",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = (1.februar(2022) til 28.februar(2022)),
                        innvilgelsesperiode = null,
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.STANS,
                        vedtakId = "v2",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2022-01-02T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2022-01-02T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = listOf(TiltakspengerVedtak.ValgtHjemmelHarIkkeRettighet.DELTAR_IKKE_PA_ARBEIDSMARKEDSTILTAK),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns vedtaksliste
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldBe listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = 1.januar(2022) til 31.januar(2022),
                        innvilgelsesperiode = 1.januar(2022) til 31.januar(2022),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "v1",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = 1.mars(2022) til 31.mars(2022),
                        innvilgelsesperiode = 1.mars(2022) til 31.mars(2022),
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                        vedtakId = "v1",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = null,
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
        }
    }

    @Test
    fun `hentVedtakDetaljer - avslag - returnerer tom liste`() {
        runBlocking {
            val expectedVedtakFraVedtak = listOf(
                TiltakspengeVedtakMedSak(
                    vedtak = TiltakspengerVedtak(
                        virkningsperiode = 1 til 31.januar(2022),
                        innvilgelsesperiode = null,
                        omgjørRammevedtakId = null,
                        omgjortAvRammevedtakId = null,
                        rettighet = TiltakspengerVedtak.Rettighet.AVSLAG,
                        vedtakId = "987654",
                        sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                        barnetillegg = null,
                        valgteHjemlerHarIkkeRettighet = listOf(TiltakspengerVedtak.ValgtHjemmelHarIkkeRettighet.FREMMET_FOR_SENT),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = Fnr.fromString("12845678901"),
                    ),
                    sak = Sak(
                        id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                        saksnummer = Saksnummer("202401011001"),
                        fnr = fnr,
                        opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                    ),
                ),
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns expectedVedtakFraVedtak
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldBe emptyList()
        }
    }

    @Test
    fun `hentVedtakDetaljer - enkelt innvilget vedtak og avslag - avslag filtreres bort`() {
        runBlocking {
            val innvilgetVedtak = TiltakspengeVedtakMedSak(
                vedtak = TiltakspengerVedtak(
                    virkningsperiode = 1 til 31.januar(2022),
                    innvilgelsesperiode = 1 til 31.januar(2022),
                    omgjørRammevedtakId = null,
                    omgjortAvRammevedtakId = null,
                    rettighet = TiltakspengerVedtak.Rettighet.TILTAKSPENGER,
                    vedtakId = "987654",
                    sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                    mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                    opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                    barnetillegg = null,
                    valgteHjemlerHarIkkeRettighet = null,
                    saksnummer = Saksnummer("202401011001"),
                    fnr = Fnr.fromString("12845678901"),
                ),
                sak = Sak(
                    id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                    saksnummer = Saksnummer("202401011001"),
                    fnr = fnr,
                    opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                ),
            )
            val avslag = TiltakspengeVedtakMedSak(
                vedtak = TiltakspengerVedtak(
                    virkningsperiode = 10 til 31.januar(2022),
                    innvilgelsesperiode = null,
                    omgjørRammevedtakId = null,
                    omgjortAvRammevedtakId = null,
                    rettighet = TiltakspengerVedtak.Rettighet.AVSLAG,
                    vedtakId = "987654123",
                    sakId = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                    mottattTidspunkt = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                    opprettet = LocalDateTime.parse("2021-01-01T00:00:00.000"),
                    barnetillegg = null,
                    valgteHjemlerHarIkkeRettighet = listOf(TiltakspengerVedtak.ValgtHjemmelHarIkkeRettighet.LIVSOPPHOLDSYTELSER),
                    saksnummer = Saksnummer("202401011001"),
                    fnr = Fnr.fromString("12845678901"),
                ),
                sak = Sak(
                    id = SakId.fromString("sak_01ARZ3NDEKTSV4RRFFQ69G5FAV"),
                    saksnummer = Saksnummer("202401011001"),
                    fnr = fnr,
                    opprettet = LocalDateTime.parse("2020-01-01T00:00:00.000"),
                ),
            )
            val expectedVedtakFraVedtak = listOf(
                innvilgetVedtak,
                avslag,
            )
            val vedtakRepo = mockk<VedtakRepo>()
            val vedtakService = HentVedtakDetaljerService(vedtakRepo)
            coEvery { vedtakRepo.hentForFnrOgPeriode(fnr, any()) } returns expectedVedtakFraVedtak
            val result = vedtakService.hentVedtakDetaljer(fnr, periode2022)
            result shouldContainExactlyInAnyOrder listOf(innvilgetVedtak)
        }
    }
}
