package no.nav.tiltakspenger.datadeling.identhendelse.infra
import io.github.oshai.kotlinlogging.KotlinLogging
import io.micrometer.core.instrument.MeterRegistry
import no.nav.tiltakspenger.datadeling.identhendelse.IdenthendelseService
import no.nav.tiltakspenger.datadeling.infra.Configuration
import no.nav.tiltakspenger.datadeling.infra.KAFKA_CONSUMER_GROUP_ID
import no.nav.tiltakspenger.libs.common.personopplysning.Fnr
import no.nav.tiltakspenger.libs.json.objectMapper
import no.nav.tiltakspenger.libs.kafka.infra.Consumer
import no.nav.tiltakspenger.libs.kafka.infra.KafkaConfig
import no.nav.tiltakspenger.libs.kafka.infra.ManagedKafkaConsumer
import org.apache.kafka.common.serialization.StringDeserializer
import org.apache.kafka.common.serialization.UUIDDeserializer
import tools.jackson.module.kotlin.readValue
import java.time.Clock
import java.util.UUID

class IdenthendelseConsumer(
    private val identhendelseService: IdenthendelseService,
    topic: String,
    groupId: String = KAFKA_CONSUMER_GROUP_ID,
    kafkaConfig: KafkaConfig = if (Configuration.isNais()) KafkaConfig.fraNaisEnv(autoOffsetReset = "earliest") else KafkaConfig(kafkaBrokers = "localhost:9092"),
    clock: Clock,
    meterRegistry: MeterRegistry,
) : Consumer<UUID, String> {
    private val log = KotlinLogging.logger { }

    private val consumer = ManagedKafkaConsumer(
        topic = topic,
        config = kafkaConfig.consumerConfig(
            keyDeserializer = UUIDDeserializer(),
            valueDeserializer = StringDeserializer(),
            groupId = groupId,
        ),
        consume = ::consume,
        kanLoggeKey = true,
        clock = clock,
        meterRegistry = meterRegistry,
    )

    override suspend fun consume(key: UUID, value: String) {
        log.info { "Mottatt identhendelse med key $key" }
        val dto: IdenthendelseDto = objectMapper.readValue(value)
        identhendelseService.behandleIdenthendelse(
            id = key,
            gammeltFnr = Fnr.fromString(dto.gammeltFnr),
            nyttFnr = Fnr.fromString(dto.nyttFnr),
        )
    }

    override fun run() = consumer.run()

    /**
     * Stopper konsumeringen ved nedstenging, slik at appen ikke etterlater en kjørende consumer.
     */
    fun stop() = consumer.stop()
}
