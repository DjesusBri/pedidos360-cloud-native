package cl.duoc.pedidos360.audit.kafka;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.slf4j.LoggerFactory;
import cl.duoc.pedidos360.audit.dto.AuditTimelineEvent;

@Component
public class AuditTimelinePublisher {
    private final KafkaTemplate<String, Object> template;
    private final String topic;
    public AuditTimelinePublisher(KafkaTemplate<String, Object> template,
            @Value("${app.kafka.topic.audit-timeline}") String topic) {
        this.template = template; this.topic = topic;
    }
    public void publish(AuditTimelineEvent event) {
        try {
            var result = template.send(topic, event.pedidoId().toString(), event).get(20, TimeUnit.SECONDS);
            LoggerFactory.getLogger(getClass()).info(
                "Timeline published eventId={} pedidoId={} topic={} partition={} offset={}",
                event.eventId(), event.pedidoId(), topic, result.getRecordMetadata().partition(),
                result.getRecordMetadata().offset());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Publicación de auditoría interrumpida", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("No se confirmó audit.timeline para eventId=" + event.eventId(), ex);
        }
    }
}
