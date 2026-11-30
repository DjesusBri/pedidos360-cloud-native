package cl.duoc.pedidos360.pedidos.kafka.producer;

import java.util.concurrent.TimeUnit;
import cl.duoc.pedidos360.pedidos.kafka.dto.OrderEvent;
import org.slf4j.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class OrderEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(OrderEventPublisher.class);
    private final KafkaTemplate<String, OrderEvent> kafka;
    private final String topic;
    public OrderEventPublisher(KafkaTemplate<String, OrderEvent> kafka,
            @Value("${app.kafka.topic.orders-events}") String topic) {
        this.kafka = kafka;
        this.topic = topic;
    }
    public void publish(OrderEvent event) {
        try {
            var result = kafka.send(topic, event.payload().pedidoId().toString(), event).get(20, TimeUnit.SECONDS);
            var metadata = result.getRecordMetadata();
            log.info("Kafka type={} eventId={} pedidoId={} topic={} partition={} offset={}",
                    event.type(), event.eventId(), event.payload().pedidoId(),
                    metadata.topic(), metadata.partition(), metadata.offset());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publicacion Kafka interrumpida", ex);
        } catch (Exception ex) {
            log.error("Error Kafka type={} eventId={} pedidoId={} topic={}",
                    event.type(), event.eventId(), event.payload().pedidoId(), topic, ex);
            throw new IllegalStateException("Kafka no confirmo el evento " + event.eventId(), ex);
        }
    }
}
