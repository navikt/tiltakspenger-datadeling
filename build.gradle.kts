import kotlinx.kover.gradle.plugin.dsl.AggregationType
import kotlinx.kover.gradle.plugin.dsl.CoverageUnit
import openapi.FlowStilNullableUnion
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import java.io.StringWriter

val ktorVersjon = "3.6.0"
val micrometerVersjon = "1.17.1"
val lz4Versjon = "1.12.0"
val testContainersVersion = "2.0.5"
val felleslibVersion = "0.0.20261209171944"

buildscript {
    repositories { mavenCentral() }
    dependencies {
        classpath("org.yaml:snakeyaml:2.7")
        constraints {
            // Kover drar inn freemarker 2.3.32 med path traversal (CVE-2026-84939); fikset i 2.3.35.
            // Låsen fjernes når Kover drar freemarker 2.3.35 eller nyere.
            add("classpath", "org.freemarker:freemarker:2.3.35")
        }
    }
}

fun isNonStable(version: String): Boolean {
    val stableKeyword = listOf("RELEASE", "FINAL", "GA").any { version.uppercase().contains(it) }
    val regex = "^[0-9,.v-]+(-r)?$".toRegex()
    val isStable = stableKeyword || regex.matches(version)
    return isStable.not()
}

plugins {
    application
    // 2.4.10 deserialiserer build cache-oppføringer usikkert, som gir kodekjøring fra en forgiftet cache (CVE-2026-53914); fikset fra 2.4.20.
    kotlin("jvm") version "2.4.20"
    // Versjon pinnes i buildSrc/build.gradle.kts
    id("com.diffplug.spotless")
    id("io.github.ben-manes.versions") version "0.61.0"
    id("org.jetbrains.kotlinx.kover") version "0.9.9"
}

repositories {
    mavenCentral()
    maven {
        url = uri("https://github-package-registry-mirror.gc.nav.no/cached/maven-release")
    }
}

dependencies {
    // Lås versjonene på alle Kotlin-komponenter til samme versjon
    implementation(platform("org.jetbrains.kotlin:kotlin-bom"))
    implementation(kotlin("stdlib"))

    // Lås alle io.netty:* til samme versjon. r2dbc-postgresql/reactor-netty (transitiv via
    // persistering-infrastruktur) drar inn netty 4.1.x, mens ktor-server-netty bruker 4.2.x.
    // Uten dette havner både netty-codec (4.1) og netty-codec-base (4.2) på classpath med
    // duplikate baseklasser (ByteToMessageDecoder m.fl.), som med `-cp lib/*` lastes i feil
    // rekkefølge og brekker HTTP-pipelinen.
    implementation(platform("io.netty:netty-bom:4.2.17.Final"))

    constraints {
        // kafka-clients (via libs:kafka) drar inn lz4-java 1.10.2, der de native XXHash-
        // implementasjonene kan krasje JVM-en på ugyldige byte-intervaller (GHSA-xx22-p4ch-683r).
        // Transitiv-only, derfor constraint og ikke en deklarert avhengighet.
        implementation("at.yawk.lz4:lz4-java:$lz4Versjon")
        // kafka-clients 4.4.0 (via libs:kafka) drar inn snappy-java 1.1.10.7 med bufferoverflyt og tjenestenekt (CVE-2026-93451, CVE-2026-108106, CVE-2026-116590); fikset i 1.1.10.9.
        implementation("org.xerial.snappy:snappy-java:1.1.10.12")
    }

    implementation("ch.qos.logback:logback-classic:1.6.3")
    implementation("net.logstash.logback:logstash-logback-encoder:9.0")
    implementation("io.github.oshai:kotlin-logging-jvm:8.0.4")
    implementation("org.jetbrains:annotations:26.1.0")
    implementation("io.arrow-kt:arrow-core:2.2.3")

    // felles lib
    implementation("no.nav.tiltakspenger.libs:common:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:persistering-domene:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:persistering-infrastruktur:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:periodisering:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:logging:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:json:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:ktor-common:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:kafka:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:texas:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:httpklient-infrastruktur:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:satser:$felleslibVersion")
    implementation("no.nav.tiltakspenger.libs:meldekort:${felleslibVersion}")
    implementation("no.nav.tiltakspenger.libs:jobber:$felleslibVersion")

    // Ktor server
    implementation("io.ktor:ktor-serialization-jackson3:$ktorVersjon")
    implementation("io.ktor:ktor-server-call-id:$ktorVersjon")
    implementation("io.ktor:ktor-server-call-logging:$ktorVersjon")
    implementation("io.ktor:ktor-server-status-pages:$ktorVersjon")
    implementation("io.ktor:ktor-server-content-negotiation:$ktorVersjon")
    implementation("io.ktor:ktor-server-core:$ktorVersjon")
    implementation("io.ktor:ktor-server-cors:$ktorVersjon")
    implementation("io.ktor:ktor-server-default-headers-jvm:$ktorVersjon")
    implementation("io.ktor:ktor-server-netty:$ktorVersjon")
    implementation("io.ktor:ktor-serialization:$ktorVersjon")
    implementation("io.ktor:ktor-server-swagger:$ktorVersjon")
    implementation("io.ktor:ktor-server-auth:$ktorVersjon")
    implementation("io.ktor:ktor-server-metrics-micrometer:$ktorVersjon")
    implementation("io.micrometer:micrometer-registry-prometheus:$micrometerVersjon")

    // DB
    implementation("org.flywaydb:flyway-database-postgresql:13.11.1")
    implementation("com.zaxxer:HikariCP:7.1.0")
    implementation("org.postgresql:postgresql:42.7.13")
    implementation("com.github.seratch:kotliquery:1.9.1")

    testImplementation(platform("org.junit:junit-bom:6.1.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.junit.jupiter:junit-jupiter-params")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation(kotlin("reflect"))
    testImplementation("org.yaml:snakeyaml:2.7")
    testImplementation("io.swagger.parser.v3:swagger-parser:2.1.48")
    testImplementation("no.nav.tiltakspenger.libs:test-common:$felleslibVersion")
    testImplementation("no.nav.tiltakspenger.libs:ktor-test-common:$felleslibVersion")
    testImplementation("no.nav.tiltakspenger.libs:auth-test-core:$felleslibVersion")
    testImplementation("io.ktor:ktor-server-test-host:$ktorVersjon")
    testImplementation(testFixtures("no.nav.tiltakspenger.libs:httpklient-infrastruktur:$felleslibVersion"))
    testImplementation(testFixtures("no.nav.tiltakspenger.libs:texas:$felleslibVersion"))
    testImplementation("no.nav.tiltakspenger.libs:persistering-test-common:$felleslibVersion")
    // Delte arkitekturregler; drar inn konsist transitivt (api-avhengighet).
    testImplementation("no.nav.tiltakspenger.libs:konsist-regler:$felleslibVersion")
}

application {
    mainClass.set("no.nav.tiltakspenger.datadeling.infra.ApplicationKt")
}

configurations.all {
    // ekskluder JUnit 4
    exclude(group = "junit", module = "junit")
}

spotless {
    kotlin {
        ktlint()
            .editorConfigOverride(
                mapOf(
                    "ktlint_standard_max-line-length" to "off",
                    "ktlint_standard_no-unused-imports" to "enabled",
                    "ktlint_standard_function-signature" to "disabled",
                    "ktlint_standard_function-expression-body" to "disabled",
                ),
            )
    }
    // Formaterer OpenAPI-kildefilene til kanonisk YAML (2 space-indent, ingen
    // tabs, konsistent quoting). `spotlessCheck` feiler hvis filene ikke er
    // formatert, og `spotlessApply` fikser dem.
    yaml {
        target("src/main/openapi/**/*.yaml")
        endWithNewline()
        trimTrailingWhitespace()
        jackson()
            .yamlFeature("WRITE_DOC_START_MARKER", false)
            .yamlFeature("MINIMIZE_QUOTES", true)
            // Unngå at Jackson bryter lange description-strenger på ~80 tegn
            // med "\\"-fortsettelse.
            .yamlFeature("SPLIT_LINES", false)
        // Kollapser nullability-union (`type:\n- <type>\n- "null"`) tilbake
        // til flow-stil etter at Jackson har block-formatert alt. Steget må
        // ligge i buildSrc som en serialiserbar named class – kotlin-lambdaer
        // og klasser definert i selve build.gradle.kts kan ikke fingerprint-es
        // av spotless.
        custom("flow-stil-nullable-union", FlowStilNullableUnion())
    }
}

tasks {
    dependencyUpdates.configure {
        rejectVersionIf {
            isNonStable(candidate.version)
        }
    }

    kotlin {
        jvmToolchain(25)
        compilerOptions {
            freeCompilerArgs.add("-Xconsistent-data-class-copy-visibility")
        }
    }

    test {
        // JUnit 5-støtte
        useJUnitPlatform()
        // https://phauer.com/2018/best-practices-unit-testing-kotlin/
        systemProperty("junit.jupiter.testinstance.lifecycle.default", "per_class")
        systemProperty("junit.jupiter.execution.parallel.enabled", "true")
        systemProperty("junit.jupiter.execution.parallel.mode.default", "concurrent")
        systemProperty("junit.jupiter.execution.parallel.mode.classes.default", "concurrent")
        testLogging {
            // Vi logger bare feilede og hoppede tester når Gradle kjører.
            events("skipped", "failed")
            exceptionFormat = TestExceptionFormat.FULL
        }
    }

    register("checkFlywayMigrationNames") {
        val sqlMigrationDir = project.file("src/main/resources/db/migration")
        val kotlinMigrationDir = project.file("src/main/kotlin/db/migration")
        doLast {
            val sqlFiles =
                sqlMigrationDir
                    .walk()
                    .filter { it.isFile && it.extension == "sql" }
                    .toList()

            val invalidSqlFiles =
                sqlFiles
                    .filterNot { it.name.matches(Regex("V[0-9]+__[a-zA-Z0-9][\\w]+\\.sql")) }
                    .map { it.name }

            if (invalidSqlFiles.isNotEmpty()) {
                throw GradleException("Invalid SQL migration filenames:\n${invalidSqlFiles.joinToString("\n")}")
            }
            val kotlinFiles =
                kotlinMigrationDir
                    .walk()
                    .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
                    .toList()

            val invalidKotlinFiles =
                kotlinFiles
                    .filterNot { it.name.matches(Regex("V[0-9]+__[a-zA-Z0-9][\\w]+\\.(kt|java)")) }
                    .map { it.name }

            if (invalidKotlinFiles.isNotEmpty()) {
                throw GradleException("Invalid Kotlin/Java migration filenames:\n${invalidKotlinFiles.joinToString("\n")}")
            }

            // Sjekk for dupliserte versjoner på tvers av ALLE migreringstyper
            val allFiles = sqlFiles + kotlinFiles
            val duplicateVersions =
                allFiles
                    .mapNotNull {
                        it.name
                            .split("__")
                            .firstOrNull()
                            ?.removePrefix("V")
                            ?.toIntOrNull()
                    }.groupBy { it }
                    .filter { it.value.size > 1 }
                    .keys

            if (duplicateVersions.isNotEmpty()) {
                throw GradleException(
                    "Duplicate version numbers found:\n${duplicateVersions.joinToString("\n") { "Version $it is used multiple times" }}",
                )
            }

            println("All migration filenames are valid and version numbers are unique.")
        }
    }

    register<Copy>("gitHooks") {
        group = "git hooks"
        description = "Installerer git-hooks fra .gitHooks/ til .git/hooks/."
        from(file(".gitHooks"))
        into(file(".git/hooks"))
        filePermissions { unix("rwxr-xr-x") }
    }
}

// --- OpenAPI-bundling ---------------------------------------------------------
// Kildefilene ligger i src/main/openapi/ og kan splittes i flere filer via
// eksterne $ref. Under bygging blir de slått sammen til én documentation.yaml
// som havner på classpath som openapi/documentation.yaml (samme sti som Swagger
// UI i KtorSetup + SwaggerRoute forventer).
//
// Vi bruker snakeyaml direkte i stedet for swagger-parser fordi sistnevnte har
// bugs på OpenAPI 3.1 som stripper "nakne" `type: string`-felt og lignende ved
// cross-file-resolving (resolveFully=false). Bundleren her er en ren tekstlig
// sammenslåing: eksterne $ref-filer slås inn der de brukes, og cross-file
// $ref-er til components/schemas/<Name>.yaml rewrites til interne
// "#/components/schemas/<Name>"-referanser.
val openApiSourceDir = layout.projectDirectory.dir("src/main/openapi")
val openApiBundleRoot = layout.buildDirectory.dir("generated/openapi")

val bundleOpenApi by tasks.registering {
    group = "openapi"
    description = "Slår sammen src/main/openapi/**.yaml til én documentation.yaml"
    val inputRoot = openApiSourceDir.file("documentation.yaml")
    val outputFile = openApiBundleRoot.map { it.dir("openapi").file("documentation.yaml") }
    inputs.dir(openApiSourceDir)
    outputs.file(outputFile)
    doLast {
        val rootFile = inputRoot.asFile
        check(rootFile.exists()) { "Fant ikke OpenAPI-rotfil: $rootFile" }
        val yaml = org.yaml.snakeyaml.Yaml()

        fun loadYaml(file: File): Any? =
            file.inputStream().use { yaml.load(it) }

        // Gjør $ref interne ved å peke på #/components/schemas/<filnavn uten .yaml>.
        fun rewriteRefs(node: Any?): Any? = when (node) {
            is Map<*, *> -> {
                val ref = node[$$"$ref"]
                if (node.size == 1 && ref is String && ref.endsWith(".yaml")) {
                    val name = ref.substringAfterLast('/').removeSuffix(".yaml")
                    mapOf($$"$ref" to "#/components/schemas/$name")
                } else {
                    node.mapValues { (_, v) -> rewriteRefs(v) }
                }
            }

            is List<*> -> node.map { rewriteRefs(it) }
            else -> node
        }

        @Suppress("UNCHECKED_CAST")
        val root = loadYaml(rootFile) as MutableMap<String, Any?>

        // Inline paths/*.yaml
        @Suppress("UNCHECKED_CAST") val paths = root["paths"] as MutableMap<String, Any?>
        for ((p, value) in paths.toMap()) {
            val ref = (value as? Map<*, *>)?.get($$"$ref") as? String ?: continue
            val file = rootFile.parentFile.resolve(ref).normalize()
            paths[p] = rewriteRefs(loadYaml(file))
        }

        // Inline components.schemas/*.yaml
        @Suppress("UNCHECKED_CAST") val components = root["components"] as MutableMap<String, Any?>
        @Suppress("UNCHECKED_CAST") val schemas = components["schemas"] as MutableMap<String, Any?>
        for ((name, value) in schemas.toMap()) {
            val ref = (value as? Map<*, *>)?.get($$"$ref") as? String ?: continue
            val file = rootFile.parentFile.resolve(ref).normalize()
            schemas[name] = rewriteRefs(loadYaml(file))
        }

        val dumperOptions = org.yaml.snakeyaml.DumperOptions().apply {
            defaultFlowStyle = org.yaml.snakeyaml.DumperOptions.FlowStyle.BLOCK
            isPrettyFlow = true
            indent = 2
            indicatorIndent = 0
            splitLines = false
        }
        val out = outputFile.get().asFile
        out.parentFile.mkdirs()
        val sw = StringWriter()
        org.yaml.snakeyaml.Yaml(dumperOptions).dump(root, sw)
        out.writeText(FlowStilNullableUnion.transformer(sw.toString()), Charsets.UTF_8)
    }
}

sourceSets.main {
    resources.srcDir(openApiBundleRoot)
}

tasks.named("processResources") { dependsOn(bundleOpenApi) }

// --- Ingen andre HTTP-klienter enn libs sin httpklient -------------------------
// Konsist-reglene (IngenAndreHttpKlienter) dekker det vi selv skriver og deklarerer.
// Denne dekker det siste hullet: en klient som kommer inn transitivt gjennom en annen
// avhengighet, uten at den står i noen import eller i denne fila.
//
// Ktor-klienten står bevisst IKKE på lista, og skal ikke legges til: `ktor-server-auth`
// eksponerer `ktor-client-core` som `api` (OAuth-provideren bruker den), så den ligger på
// både compile- og runtime-classpathen så lenge vi bruker ktor sin server-auth. Ktor-klienten
// håndheves derfor i kilden (konsist-regelen) og i byggfila, ikke her.
val verifiserHttpKlienter =
    tasks.register("verifiserHttpKlienter") {
        group = "verification"
        description = "Feiler hvis en annen HTTP-klient enn libs sin httpklient ligger på runtime-classpathen."
        // Lista ligger inne i tasken, ikke som script-val: configuration cache kan ikke
        // serialisere referanser til byggskript-objekter fanget i doLast.
        val forbudteHttpKlienter =
            listOf(
                "com.squareup.okhttp3",
                "com.squareup.retrofit2",
                "org.apache.httpcomponents",
                "com.github.kittinunf.fuel",
                "com.konghq:unirest",
                "io.vertx:vertx-web-client",
                "org.http4k:http4k-client",
                "io.github.openfeign",
            )
        val artefakter = configurations.named("runtimeClasspath").get().incoming.artifacts
        // Filene som input gir Gradle task-avhengighetene: uten dem kan ikke artefaktene slås opp
        // før jar-taskene til et inkludert bygg har kjørt (composite build mot libs).
        inputs.files(artefakter.artifactFiles).withPropertyName("runtimeClasspath")
        val runtimeKomponenter =
            artefakter.resolvedArtifacts
                .map { liste -> liste.map { artefakt -> artefakt.id.componentIdentifier.displayName } }
        doLast {
            val funn = runtimeKomponenter.get().filter { komponent -> forbudteHttpKlienter.any { it in komponent } }
            if (funn.isNotEmpty()) {
                throw GradleException(
                    "Andre HTTP-klienter enn libs sin httpklient på runtime-classpathen:\n" +
                        funn.distinct().sorted().joinToString("\n") { "- $it" },
                )
            }
        }
    }

tasks.named("check") { dependsOn(verifiserHttpKlienter) }

// --- Kover --------------------------------------------------------------------
// Krever 100 % linjedekning for HELE produksjonskoden, med en eksplisitt ekskluderingsliste.
// Dekningen verifiseres på `check`, og bygget feiler hvis terskelen ikke holdes.
// Rapporter genereres ved å kjøre koverHtmlReport eller koverXmlReport.
//
// Hvorfor excludes og ikke includes: en includes-liste over klassenavn må vedlikeholdes manuelt
// ved hver navne- og pakkeendring, og et mønster som slutter å matche gjør at dekningen stille
// forsvinner i stedet for å feile. Med excludes er ny kode dekket som standard, og en fil kan
// bare unntas ved at noen skriver den inn her — med en begrunnelse.
//
// Alt som står her skal ha en grunn til at det ikke lar seg dekke fra test.
// «Ikke skrevet test enda» er ikke en slik grunn; da hører linja hjemme i en TODO med issue.
kover {
    reports {
        total {
            filters {
                excludes {
                    classes(
                        // Bootstrap: main() og startApp-oppkoblingen kjører aldri fra test.
                        "no.nav.tiltakspenger.datadeling.infra.ApplicationKt*",
                        // Leser global system-env; DEV/PROD-grenene krever JVM-global mutasjon å nå.
                        // Konsistent med resten av flåten (soknad-api, journalposthendelser).
                        "no.nav.tiltakspenger.datadeling.infra.Configuration*",
                        "no.nav.tiltakspenger.datadeling.infra.EnvironmentConfig*",
                        "no.nav.tiltakspenger.datadeling.infra.LocalConfig*",
                        "no.nav.tiltakspenger.datadeling.infra.DevConfig*",
                        "no.nav.tiltakspenger.datadeling.infra.ProdConfig*",
                        // Produksjonsoppkoblingen: lazy-feltene her bygger ekte datasource, Kafka-produsent
                        // og HTTP-klienter. Tester bruker TestApplicationContextMedInMemoryDb, som overstyrer dem.
                        "no.nav.tiltakspenger.datadeling.infra.ApplicationContext",
                    )
                }
            }
            verify {
                onCheck = true
                rule("all produksjonskode utenom ekskluderingslista skal ha 100 % linjedekning") {
                    bound {
                        minValue = 100
                        coverageUnits = CoverageUnit.LINE
                        aggregationForGroup = AggregationType.COVERED_PERCENTAGE
                    }
                }
            }
        }
    }
}

tasks.named("koverXmlReport") {
    val xmlReport = layout.buildDirectory.file("reports/kover/report.xml")
    doLast {
        val xml = xmlReport.get().asFile
        val classCount = xml.readText().split("<class ").size - 1
        if (classCount == 0) throw GradleException("Kover-rapporten inneholder ingen klasser – ekskluderingslista er trolig for grådig.")
    }
}

