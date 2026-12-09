package no.nav.tiltakspenger.datadeling.testdata

import no.nav.tiltakspenger.datadeling.sak.Sak
import no.nav.tiltakspenger.libs.common.SakId
import no.nav.tiltakspenger.libs.common.Saksnummer
import no.nav.tiltakspenger.libs.common.fixedClock
import no.nav.tiltakspenger.libs.common.nå
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import no.nav.tiltakspenger.libs.common.random
import java.time.LocalDateTime
import java.util.concurrent.atomic.AtomicLong

object SakMother {
    private val saksnummerTeller = AtomicLong(202401011000L)

    fun sak(
        id: String = SakId.random().toString(),
        saksnummer: String = saksnummerTeller.incrementAndGet().toString(),
        fnr: Fnr = Fnr.random(),
        opprettet: LocalDateTime = nå(fixedClock),
    ): Sak = Sak(
        id = SakId.fromString(id),
        fnr = fnr,
        saksnummer = Saksnummer(saksnummer),
        opprettet = opprettet,
    )
}
