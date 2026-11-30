package cl.duoc.pedidos360.pedidos.kafka;

import cl.duoc.pedidos360.pedidos.kafka.producer.OrderEventPublisher;
import cl.duoc.pedidos360.pedidos.repository.EventoPedidoRepository;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "kafka.dispatch.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaEventoPedidoDispatcher {
    private static final Logger log = LoggerFactory.getLogger(KafkaEventoPedidoDispatcher.class);
    private final EventoPedidoRepository repository;
    private final OrderEventLoader loader;
    private final OrderEventPublisher publisher;

    public KafkaEventoPedidoDispatcher(EventoPedidoRepository repository,
            OrderEventLoader loader, OrderEventPublisher publisher) {
        this.repository = repository;
        this.loader = loader;
        this.publisher = publisher;
    }

    @Scheduled(fixedDelayString = "${kafka.dispatch.interval-ms:5000}")
    public void enviarPendientes() {
        for (var evento : repository.findTop50ByPublicadoKafkaFalseOrderByTimestampAsc()) {
            try {
                publisher.publish(loader.load(evento));
                repository.marcarPublicadoKafka(evento.getEventId());
                evento.marcarPublicadoKafka();
            } catch (RuntimeException ex) {
                log.error("Kafka pendiente eventId={} pedidoId={}", evento.getEventId(), evento.getPedidoId(), ex);
                break; // no adelantar eventos posteriores a uno que aun no fue confirmado
            }
        }
    }
}
