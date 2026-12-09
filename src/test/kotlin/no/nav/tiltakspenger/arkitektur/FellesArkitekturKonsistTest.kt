package no.nav.tiltakspenger.arkitektur

import com.lemonappdev.konsist.api.Konsist
import no.nav.tiltakspenger.libs.konsist.BoundaryKlasser
import no.nav.tiltakspenger.libs.konsist.DomeneImportWhitelist
import no.nav.tiltakspenger.libs.konsist.EnSetningPerLinje
import no.nav.tiltakspenger.libs.konsist.InfraImport
import no.nav.tiltakspenger.libs.konsist.IngenAndreHttpKlienter
import no.nav.tiltakspenger.libs.konsist.IngenBackticksUtenMellomrom
import no.nav.tiltakspenger.libs.konsist.IngenClockDefault
import no.nav.tiltakspenger.libs.konsist.IngenClockSystem
import no.nav.tiltakspenger.libs.konsist.IngenGlobalMocking
import no.nav.tiltakspenger.libs.konsist.IngenHardkodedeFnr
import no.nav.tiltakspenger.libs.konsist.IngenImportKunForKDoc
import no.nav.tiltakspenger.libs.konsist.IngenInternalModifier
import no.nav.tiltakspenger.libs.konsist.IngenJUnit4
import no.nav.tiltakspenger.libs.konsist.IngenJUnitLivssyklus
import no.nav.tiltakspenger.libs.konsist.IngenJackson2
import no.nav.tiltakspenger.libs.konsist.IngenJupiterAsserts
import no.nav.tiltakspenger.libs.konsist.IngenLocalDateTimeNow
import no.nav.tiltakspenger.libs.konsist.IngenLokaleJacksonMappere
import no.nav.tiltakspenger.libs.konsist.IngenMuterbareTestfelter
import no.nav.tiltakspenger.libs.konsist.IngenNowUtenClock
import no.nav.tiltakspenger.libs.konsist.IsolertDatabasetestKonvensjon
import no.nav.tiltakspenger.libs.konsist.JsonbSkriving
import no.nav.tiltakspenger.libs.konsist.LoggmaskertDeklarererToString
import no.nav.tiltakspenger.libs.konsist.Testparallellitet
import no.nav.tiltakspenger.libs.konsist.TilstandsfulleTyperBareIKlasser
import no.nav.tiltakspenger.libs.konsist.WireMockKunForWireFormat
import org.junit.jupiter.api.Test
import java.nio.file.Path

/**
 * Kjører de delte arkitekturreglene fra tiltakspenger-libs (`konsist-regler`) på dette repoet.
 */
class FellesArkitekturKonsistTest {
    @Test
    fun `produksjonskode bruker Jackson 3, ikke Jackson 2`() {
        IngenJackson2.assert(Konsist.scopeFromProduction())
    }

    /**
     * `internal` avgrenser til kompileringsmodulen, og dette er et enmodul-repo som ikke publiseres.
     * Modifikatoren ville derfor sett ut som en tilgangsgrense uten å være en; `private` er den eneste grensen vi faktisk har her.
     */
    @Test
    fun `ingen internal-modifikator`() {
        IngenInternalModifier.assert(Konsist.scopeFromProject())
    }

    @Test
    fun `testkode bruker JUnit 5, ikke JUnit 4`() {
        IngenJUnit4.assert(Konsist.scopeFromTest())
    }

    @Test
    fun `testkode bruker Kotest assertions, ikke Jupiter Assertions`() {
        IngenJupiterAsserts.assert(Konsist.scopeFromTest())
    }

    @Test
    fun `ingen lokale Jackson-mappere — bruk objectMapper fra libs-json`() {
        IngenLokaleJacksonMappere.assert(Konsist.scopeFromProject())
    }

    @Test
    fun `kun infra-pakker kan importere infra-pakker`() {
        InfraImport.assert(Konsist.scopeFromProduction())
    }

    @Test
    fun `domene-filer importerer kun tillatte pakker`() {
        DomeneImportWhitelist.assert(
            scope = Konsist.scopeFromProduction(),
            erDomenepakke = { pakke -> pakke.startsWith("no.nav.tiltakspenger.datadeling") },
            tillattePakker = listOf(
                "arrow.core",
                "io.github.oshai.kotlinlogging",
                "java.time",
                "java.util",
                "kotlin",
                "no.nav.tiltakspenger.libs.common",
                "no.nav.tiltakspenger.libs.dato",
                "no.nav.tiltakspenger.libs.httpklient",
                "no.nav.tiltakspenger.libs.logging",
                "no.nav.tiltakspenger.libs.meldekort",
                "no.nav.tiltakspenger.libs.periode",
                "no.nav.tiltakspenger.libs.periodisering",
                "no.nav.tiltakspenger.libs.persistering.domene",
                "no.nav.tiltakspenger.libs.satser",
                "no.nav.tiltakspenger.libs.tid",
                "no.nav.tiltakspenger.datadeling",
            ),
        )
    }

    @Test
    fun `boundary-klasser ligger i infra-pakker`() {
        BoundaryKlasser.assert(Konsist.scopeFromProduction())
    }

    @Test
    fun `henter aldri nåtid uten Clock`() {
        IngenNowUtenClock.assert(Konsist.scopeFromProject())
    }

    @Test
    fun `bruk nå fra libs-common, ikke LocalDateTime-now`() {
        IngenLocalDateTimeNow.assert(Konsist.scopeFromProject())
    }

    @Test
    fun `Clock-parametre har ikke default-verdi i produksjonskode`() {
        IngenClockDefault.assert(Konsist.scopeFromProduction())
    }

    /**
     * Produksjonskoden er fri for andre HTTP-klienter etter httpklient-migreringen, så regelen trenger ingen unntak her.
     */
    @Test
    fun `ingen andre http-klienter enn libs httpklient i produksjonskode`() {
        IngenAndreHttpKlienter.assertIngenKlienterIProduksjonskode(Konsist.scopeFromProduction())
    }

    /**
     * Testkoden får bruke `testApplication`-klienten, som kjører i minnet uten sokkel, men ikke lage ekte nettverksklienter.
     * Eksterne kall testes med produksjonsklienten over `FakeHttpTransport`, ikke med en klientmotor eller et fremmed klientbibliotek.
     */
    @Test
    fun `ingen ekte http-klienter i testkode`() {
        IngenAndreHttpKlienter.assertIngenKlienterITestkode(Konsist.scopeFromTest())
    }

    /** Fanger en klientavhengighet som er deklarert i byggfila, også før noen har tatt den i bruk. */
    @Test
    fun `ingen andre http-klienter deklarert i byggfila`() {
        IngenAndreHttpKlienter.assertIngenKlientavhengigheter(repoRot())
    }

    @Test
    fun `kdoc og kommentarer har maks en setning per linje`() {
        EnSetningPerLinje.assertFlereSetningerIKommentarer(Konsist.scopeFromProject())
    }

    @Test
    fun `kdoc og kommentarer brekker ikke en setning over flere linjer`() {
        EnSetningPerLinje.assertBrukneSetningerIKommentarer(Konsist.scopeFromProject())
    }

    @Test
    fun `markdown-filer har maks en setning per linje`() {
        EnSetningPerLinje.assertFlereSetningerIMarkdown(repoRot())
    }

    @Test
    fun `markdown-filer brekker ikke en setning over flere linjer`() {
        EnSetningPerLinje.assertBrukneSetningerIMarkdown(repoRot())
    }

    @Test
    fun `ingen importer som kun brukes i kdoc`() {
        IngenImportKunForKDoc.assert(Konsist.scopeFromProject())
    }

    @Test
    fun `ingen ellevesifrede tall er hardkodet`() {
        IngenHardkodedeFnr.assert(repoRot())
    }

    @Test
    fun `loggmaskerte data-klasser deklarerer egen toString`() {
        LoggmaskertDeklarererToString.assert(Konsist.scopeFromProduction())
    }

    @Test
    fun `systemklokka hentes kun i komposisjonsroten`() {
        IngenClockSystem.assert(
            scope = Konsist.scopeFromProject(),
            unntatteFilstier = setOf("infra/Application.kt"),
        )
    }

    /**
     * `Application.kt` er komposisjonsroten der `start()` og `bakgrunnsprosessoppsett()` kobler opp applikasjonskonteksten.
     */
    @Test
    fun `tilstandsfulle typer lever kun i klasser som eier dem`() {
        TilstandsfulleTyperBareIKlasser.assert(
            scope = Konsist.scopeFromProduction(),
            unntatteFilstier = setOf("infra/Application.kt"),
        )
    }

    @Test
    fun `ingen global mocking i testkode`() {
        IngenGlobalMocking.assert(Konsist.scopeFromTest())
    }

    @Test
    fun `ingen JUnit-livssyklusannotasjoner i testkode`() {
        IngenJUnitLivssyklus.assert(Konsist.scopeFromTest())
    }

    @Test
    fun `ingen muterbare felter i testklasser`() {
        IngenMuterbareTestfelter.assert(Konsist.scopeFromTest())
    }

    /**
     * Denne fila importerer selve regelklassen `WireMockKunForWireFormat`, og unntas derfor fra det importbaserte søket.
     */
    @Test
    fun `ingen wiremock i testkode`() {
        WireMockKunForWireFormat.assert(
            scope = Konsist.scopeFromTest(),
            tillatteFiler = setOf("arkitektur/FellesArkitekturKonsistTest.kt"),
        )
    }

    @Test
    fun `ingen backticks rundt navn uten mellomrom`() {
        IngenBackticksUtenMellomrom.assert(Konsist.scopeFromProject())
    }

    @Test
    fun `jsonb-parametre skrives som bar cast`() {
        JsonbSkriving.assertBarCast(Konsist.scopeFromProduction())
    }

    @Test
    fun `ingen PGobject i produksjonskode`() {
        JsonbSkriving.assertIngenPGobject(Konsist.scopeFromProduction())
    }

    @Test
    fun `jsonb-skanningen treffer databaselaget`() {
        JsonbSkriving.assertFinnerJsonbParametre(Konsist.scopeFromProduction(), minstAntallFiler = 3)
    }

    @Test
    fun `testparallellitet er likt konfigurert i build-fila og junit-platform-properties`() {
        Testparallellitet.assert(
            rot = repoRot(),
            ekstraInnstillinger = mapOf("junit.jupiter.testinstance.lifecycle.default" to "per_class"),
        )
    }

    @Test
    fun `isolerte databasetester er annotert med IsolatedDatabaseTest`() {
        IsolertDatabasetestKonvensjon.assertRunIsolatedHarAnnotasjon(Konsist.scopeFromTest())
    }

    @Test
    fun `isolerte databasetester begrunner isolasjonen`() {
        IsolertDatabasetestKonvensjon.assertRunIsolatedHarBegrunnelse(Konsist.scopeFromTest())
    }

    /** Enmodul-repo: testens arbeidskatalog er repo-rota. */
    private fun repoRot(): Path = Path.of(System.getProperty("user.dir"))
}
