package no.nav.tiltakspenger.datadeling.infra.exception

import io.github.oshai.kotlinlogging.KotlinLogging
import io.ktor.server.application.ApplicationCall
import io.ktor.server.request.uri
import no.nav.tiltakspenger.libs.ktor.common.ErrorJson
import no.nav.tiltakspenger.libs.ktor.common.respond500InternalServerError
import no.nav.tiltakspenger.libs.logging.Sikkerlogg
import no.nav.tiltakspenger.libs.logging.maskert

object ExceptionHandler {
    val logger = KotlinLogging.logger {}
    suspend fun handle(
        call: ApplicationCall,
        cause: Throwable,
    ) {
        val uri = call.request.uri
        logger.error(cause.maskert()) { "Ktor mottok exception i ytterste lag. Uri: $uri." }
        Sikkerlogg.error(cause) { "Ktor mottok exception i ytterste lag. Uri: $uri." }
        call.respond500InternalServerError(
            ErrorJson(
                "Noe gikk galt på serversiden",
                "server_feil",
            ),
        )
    }
}
