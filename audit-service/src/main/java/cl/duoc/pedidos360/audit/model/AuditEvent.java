package cl.duoc.pedidos360.audit.model;
import jakarta.persistence.*;
import java.time.Instant;
import cl.duoc.pedidos360.audit.kafka.dto.OrderEvent;
import cl.duoc.pedidos360.audit.dto.AuditTimelineEvent;

@Entity
@Table(name = "audit_events", indexes = @Index(name = "idx_audit_pedido_time", columnList = "pedidoId,eventTimestamp"))
public class AuditEvent {
    @Id @Column(length = 100) private String eventId;
    private String type;
    private Long pedidoId;
    private String usuario;
    private String estadoAnterior;
    private String estadoNuevo;
    private Instant eventTimestamp;
    private Instant processedAt;
    @Column(length = 100) private String traceId;
    @Column(length = 100) private String correlationId;
    private boolean timelinePublished;
    @Column(length = 64, nullable = false) private String fingerprint;
    protected AuditEvent() {}
    public AuditEvent(OrderEvent e, String fingerprint) {
        eventId = e.eventId(); type = e.type(); pedidoId = e.payload().pedidoId();
        usuario = e.payload().usuario(); estadoAnterior = e.payload().estadoAnterior();
        estadoNuevo = e.payload().estadoNuevo(); eventTimestamp = e.timestamp();
        processedAt = Instant.now(); traceId = e.traceId(); correlationId = e.correlationId();
        this.fingerprint = fingerprint;
    }
    public String getEventId() { return eventId; }
    public boolean isTimelinePublished() { return timelinePublished; }
    public String getFingerprint() { return fingerprint; }
    public void markPublished() { timelinePublished = true; }
    public AuditTimelineEvent toDto() {
        return new AuditTimelineEvent(eventId, type, pedidoId, usuario, estadoAnterior, estadoNuevo,
                eventTimestamp, processedAt, traceId, correlationId);
    }
}
