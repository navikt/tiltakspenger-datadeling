package no.nav.tiltakspenger.datadeling.testutils

import org.junit.jupiter.api.parallel.ResourceAccessMode
import org.junit.jupiter.api.parallel.ResourceLock

const val ISOLATED_DATABASE_RESOURCE = "tiltakspenger.isolated-database"

/**
 * Markerer en test som kjører med `runIsolated = true`, slik at JUnit serialiserer den mot andre isolerte databasetester.
 */
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
@ResourceLock(ISOLATED_DATABASE_RESOURCE, mode = ResourceAccessMode.READ_WRITE)
annotation class IsolatedDatabaseTest
