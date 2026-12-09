package no.nav.tiltakspenger.datadeling.behandling.infra

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import kotliquery.Row
import no.nav.tiltakspenger.libs.periode.Periode
import org.junit.jupiter.api.Test
import java.lang.reflect.Proxy
import java.sql.Date
import java.sql.ResultSet
import java.sql.Timestamp
import java.time.LocalDate

/**
 * Halve perioder avvises av check-constraintet i V33, så denne vakten kan ikke nås gjennom en ekte database.
 * Den testes derfor direkte, mot en rad som bryter invarianten.
 */
class BehandlingsperiodeFraRowTest {

    @Test
    fun `begge datoene satt gir en periode`() {
        behandlingsperiodeFraRow(row(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31))) shouldBe
            Periode(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 31))
    }

    @Test
    fun `ingen av datoene satt gir ingen periode`() {
        behandlingsperiodeFraRow(row(null, null)) shouldBe null
    }

    @Test
    fun `kun fra og med satt avvises`() {
        shouldThrow<IllegalStateException> { behandlingsperiodeFraRow(row(LocalDate.of(2024, 1, 1), null)) }
    }

    @Test
    fun `kun til og med satt avvises`() {
        shouldThrow<IllegalStateException> { behandlingsperiodeFraRow(row(null, LocalDate.of(2024, 1, 31))) }
    }

    private fun row(fraOgMed: LocalDate?, tilOgMed: LocalDate?): Row {
        val verdier = mapOf(
            "fra_og_med" to fraOgMed?.let(Date::valueOf),
            "til_og_med" to tilOgMed?.let(Date::valueOf),
            "behandling_id" to "behandlingId",
        )
        val resultSet = Proxy.newProxyInstance(
            ResultSet::class.java.classLoader,
            arrayOf(ResultSet::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getDate", "getString", "getObject" -> verdier[args?.firstOrNull()]
                "getTimestamp" -> (verdier[args?.firstOrNull()] as? Date)?.toLocalDate()?.atStartOfDay()?.let(Timestamp::valueOf)
                "wasNull" -> false
                else -> throw UnsupportedOperationException("Uventet kall mot ResultSet: ${method.name}")
            }
        } as ResultSet
        return Row(resultSet)
    }
}
