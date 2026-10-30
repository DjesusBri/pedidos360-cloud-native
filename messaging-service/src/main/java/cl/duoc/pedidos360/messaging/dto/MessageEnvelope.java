package cl.duoc.pedidos360.messaging.dto;

import java.time.Instant;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record MessageEnvelope(@NotBlank String type, @NotNull UUID eventId,
        @NotNull Instant timestamp, @NotNull UUID traceId, @NotNull UUID correlationId,
        @NotNull @Valid OrderPayload payload) {
    public static final String ORDER_CHANGED = "PEDIDO_ESTADO_CAMBIADO";
    public static final String EMAIL = "EMAIL_SEND";
    public static final String KITCHEN = "KITCHEN_TICKET";
    public static final String INVOICE = "INVOICE_GEN";

    public MessageEnvelope command(String commandType) {
        return new MessageEnvelope(commandType, eventId, timestamp, traceId, correlationId, payload);
    }
}
