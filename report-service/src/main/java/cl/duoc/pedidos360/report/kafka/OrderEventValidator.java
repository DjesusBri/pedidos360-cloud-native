package cl.duoc.pedidos360.report.kafka;

import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;

@Component
public class OrderEventValidator {
    private final Validator validator;
    public OrderEventValidator(Validator validator) { this.validator = validator; }
    public void validate(OrderEvent event, String key) {
        if (event == null || !validator.validate(event).isEmpty()) {
            throw new IllegalArgumentException("OrderEvent inválido");
        }
        String expected = switch (event.type()) {
            case "OrderCreated" -> "CREADO";
            case "OrderAccepted" -> "ACEPTADO";
            case "OrderPreparing" -> "EN_PREPARACION";
            case "OrderDispatched" -> "DESPACHADO";
            case "OrderDelivered" -> "ENTREGADO";
            case "OrderCancelled" -> "CANCELADO";
            default -> throw new IllegalArgumentException("Tipo de evento desconocido");
        };
        if (!expected.equals(event.payload().estadoNuevo())
                || !event.payload().pedidoId().toString().equals(key)) {
            throw new IllegalArgumentException("Tipo/estado o key/pedidoId incoherente");
        }
    }
}
