package cl.duoc.pedidos360.kafkaadmin.config;
import java.util.*;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import cl.duoc.pedidos360.kafkaadmin.dto.CreateTopicRequest;
import cl.duoc.pedidos360.kafkaadmin.service.KafkaAdminService;

@Component
@ConditionalOnProperty(name = "app.kafka.provision.enabled", havingValue = "true")
public class TopicProvisioner implements ApplicationRunner {
    private final KafkaAdminService service;
    public TopicProvisioner(KafkaAdminService service) { this.service = service; }
    @Override
    public void run(ApplicationArguments args) {
        var existing = new HashSet<>(service.topics());
        for (var request : definitions()) {
            if (!existing.contains(request.name())) {
                try { service.create(request); }
                catch (ResponseStatusException ex) {
                    if (ex.getStatusCode() != HttpStatus.CONFLICT) throw ex;
                }
            }
        }
    }
    public static List<CreateTopicRequest> definitions() {
        return List.of(topic("orders.events", "delete", "259200000"),
                topic("audit.timeline", "compact,delete", "1209600000"),
                topic("orders.events.audit.DLT", "delete", "604800000"),
                topic("orders.events.report.DLT", "delete", "604800000"));
    }
    private static CreateTopicRequest topic(String name, String cleanup, String retention) {
        return new CreateTopicRequest(name, 3, (short) 1,
                Map.of("cleanup.policy", cleanup, "retention.ms", retention));
    }
}
