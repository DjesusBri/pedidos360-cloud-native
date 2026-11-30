package cl.duoc.pedidos360.audit;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import cl.duoc.pedidos360.audit.kafka.dto.*;
final class Events {
    static OrderEvent event(String id, String type, String state, long seconds) {
        return new OrderEvent(type, id, Instant.parse("2026-01-01T10:00:00Z").plusSeconds(seconds),
                id, id, new OrderEventPayload(1L, "cliente", "CREADO", state, new BigDecimal("20.00"),
                List.of(new OrderItemEvent(2L, "Producto", 2, new BigDecimal("10.00"), new BigDecimal("20.00")))));
    }
}
