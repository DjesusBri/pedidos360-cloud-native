package cl.duoc.pedidos360.audit.dto;
import java.time.Instant;
public record AuditTimelineEvent(String eventId, String type, Long pedidoId, String usuario,
        String estadoAnterior, String estadoNuevo, Instant timestamp, Instant processedAt,
        String traceId, String correlationId) {}
