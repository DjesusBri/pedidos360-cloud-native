package cl.duoc.pedidos360.report.kafka;

import java.time.Duration;
import java.util.*;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.*;
import org.springframework.kafka.support.serializer.*;
import org.springframework.util.backoff.FixedBackOff;
import org.slf4j.LoggerFactory;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;

@Configuration
public class KafkaConsumerConfig {
    @Bean
    public ProducerFactory<String, Object> producerFactory(
            @Value("${spring.kafka.bootstrap-servers}") String servers) {
        Map<String, Object> props = new HashMap<>();
        props.put("bootstrap.servers", servers);
        props.put("acks", "all");
        props.put("enable.idempotence", true);
        props.put("max.block.ms", 5000);
        props.put("request.timeout.ms", 5000);
        props.put("delivery.timeout.ms", 15000);
        // Preserve malformed JSON bytes in DLT instead of encoding them as JSON/base64.
        Map<Class<?>, Serializer<?>> serializers = new LinkedHashMap<>();
        serializers.put(byte[].class, new ByteArraySerializer());
        serializers.put(Object.class, new JacksonJsonSerializer<>().noTypeInfo());
        return new DefaultKafkaProducerFactory<>(props, new StringSerializer(),
                new DelegatingByTypeSerializer(serializers, true));
    }

    @Bean
    public KafkaTemplate<String, Object> kafkaTemplate(ProducerFactory<String, Object> factory) {
        return new KafkaTemplate<>(factory);
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, Object> template,
            @Value("${app.kafka.topic.dlt}") String dlt) {
        var recoverer = new DeadLetterPublishingRecoverer(template,
                (record, error) -> new TopicPartition(dlt, record.partition()));
        recoverer.setFailIfSendResultIsError(true);
        recoverer.setWaitForSendResultTimeout(Duration.ofSeconds(20));
        var handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
        handler.addNotRetryableExceptions(IllegalArgumentException.class);
        handler.setRetryListeners((record, error, attempt) -> {
            OrderEvent event = record.value() instanceof OrderEvent e ? e : null;
            LoggerFactory.getLogger(KafkaConsumerConfig.class).error(
                "Kafka failure topic={} partition={} offset={} eventId={} pedidoId={} attempt={}",
                record.topic(), record.partition(), record.offset(),
                event == null ? null : event.eventId(),
                event == null || event.payload() == null ? null : event.payload().pedidoId(), attempt, error);
        });
        return handler;
    }
}
