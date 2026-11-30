package cl.duoc.pedidos360.audit.kafka;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import cl.duoc.pedidos360.audit.kafka.dto.OrderEvent;
import cl.duoc.pedidos360.audit.service.AuditService;

@Component
public class OrderEventConsumer {
    private final AuditService service;
    private final AuditTimelinePublisher publisher;
    private final OrderEventValidator validator;
    public OrderEventConsumer(AuditService service, AuditTimelinePublisher publisher, OrderEventValidator validator) {
        this.service = service; this.publisher = publisher; this.validator = validator;
    }
    @KafkaListener(topics = "${app.kafka.topic.orders-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, OrderEvent> record) {
        validator.validate(record.value(), record.key());
        // The database commit completes before publishing. Redelivery resumes pending publication.
        var audit = service.record(record.value());
        if (!audit.isTimelinePublished()) {
            publisher.publish(audit.toDto());
            service.markPublished(audit.getEventId());
        }
    }
}
