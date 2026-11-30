package cl.duoc.pedidos360.audit.service;
import java.util.List;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import cl.duoc.pedidos360.audit.kafka.dto.OrderEvent;
import cl.duoc.pedidos360.audit.kafka.EventFingerprint;
import cl.duoc.pedidos360.audit.model.AuditEvent;
import cl.duoc.pedidos360.audit.repository.AuditRepository;
import cl.duoc.pedidos360.audit.dto.AuditTimelineEvent;

@Service
public class AuditService {
    private final AuditRepository repository;
    private final EntityManager em;
    private final EventFingerprint fingerprint;
    public AuditService(AuditRepository repository, EntityManager em, EventFingerprint fingerprint) {
        this.repository = repository; this.em = em; this.fingerprint = fingerprint;
    }
    @Transactional
    public AuditEvent record(OrderEvent event) {
        String hash = fingerprint.of(event);
        var existing = repository.findById(event.eventId());
        if (existing.isPresent()) {
            if (!existing.get().getFingerprint().equals(hash)) {
                throw new IllegalArgumentException("eventId reutilizado con contenido diferente");
            }
            return existing.get();
        }
        var audit = new AuditEvent(event, hash);
        em.persist(audit);
        em.flush();
        return audit;
    }
    @Transactional
    public void markPublished(String eventId) {
        repository.findById(eventId).orElseThrow().markPublished();
    }
    @Transactional(readOnly = true)
    public List<AuditTimelineEvent> timeline(Long pedidoId) {
        return (pedidoId == null ? repository.findAllByOrderByEventTimestampAscEventIdAsc()
                : repository.findByPedidoIdOrderByEventTimestampAscEventIdAsc(pedidoId))
                .stream().map(AuditEvent::toDto).toList();
    }
    @Transactional(readOnly = true)
    public AuditTimelineEvent event(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento no encontrado")).toDto();
    }
}
