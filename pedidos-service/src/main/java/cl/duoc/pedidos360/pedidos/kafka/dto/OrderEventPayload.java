package cl.duoc.pedidos360.pedidos.kafka.dto;

import java.math.BigDecimal;
import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record OrderEventPayload(@NotNull @Positive Long pedidoId, @NotBlank String usuario,
        @NotBlank String estadoAnterior, @NotBlank String estadoNuevo,
        @NotNull @DecimalMin("0.0") BigDecimal total,
        @NotNull List<@NotNull @Valid OrderItemEvent> items) {}
