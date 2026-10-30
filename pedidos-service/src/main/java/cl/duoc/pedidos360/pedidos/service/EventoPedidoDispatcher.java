package cl.duoc.pedidos360.pedidos.service;

import cl.duoc.pedidos360.pedidos.repository.EventoPedidoRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "messaging.dispatch.enabled", havingValue = "true", matchIfMissing = true)
public class EventoPedidoDispatcher {
    private static final Logger log = LoggerFactory.getLogger(EventoPedidoDispatcher.class);
    private final EventoPedidoRepository repository;
    private final MessagingClientService client;

    public EventoPedidoDispatcher(EventoPedidoRepository repository, MessagingClientService client) {
        this.repository = repository;
        this.client = client;
    }

    @Scheduled(fixedDelayString = "${messaging.dispatch.interval-ms:5000}")
    public void enviarPendientes() {
        for (var evento : repository.findTop50ByEnviadoFalseOrderByTimestampAsc()) {
            try {
                client.enviar(evento);
                evento.marcarEnviado();
                repository.save(evento);
            } catch (RuntimeException ex) {
                log.warn("Evento {} pendiente de entrega HTTP a messaging-service ({})",
                        evento.getEventId(), ex.getClass().getSimpleName());
                break; // conserva orden y evita insistir por cada evento durante una caida
            }
        }
    }
}
