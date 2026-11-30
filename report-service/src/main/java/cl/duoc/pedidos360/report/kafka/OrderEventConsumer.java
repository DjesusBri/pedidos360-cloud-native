package cl.duoc.pedidos360.report.kafka;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;
import cl.duoc.pedidos360.report.service.ReportService;
@Component
public class OrderEventConsumer {
    private final ReportService service;
    private final OrderEventValidator validator;
    public OrderEventConsumer(ReportService service, OrderEventValidator validator) {
        this.service = service; this.validator = validator;
    }
    @KafkaListener(topics = "${app.kafka.topic.orders-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(ConsumerRecord<String, OrderEvent> record) {
        validator.validate(record.value(), record.key());
        service.process(record.value());
    }
}
