package no.nav.tiltakspenger.datadeling.testutils

import no.nav.tiltakspenger.libs.auth.test.core.JwtGenerator
import no.nav.tiltakspenger.libs.common.TikkendeKlokke
import no.nav.tiltakspenger.libs.texas.client.TexasClientFake
import java.time.Clock

class TestApplicationContext(
    val clock: Clock = TikkendeKlokke(),
) {
    val jwtGenerator = JwtGenerator(clock = clock)
    val texasClient = TexasClientFake(clock)
}
