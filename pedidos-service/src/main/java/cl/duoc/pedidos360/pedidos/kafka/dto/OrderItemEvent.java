package cl.duoc.pedidos360.pedidos.kafka.dto;

import java.math.BigDecimal;
import jakarta.validation.constraints.*;

public record OrderItemEvent(@NotNull @Positive Long productoId, @NotBlank String nombre,
        @NotNull @Positive Integer cantidad, @NotNull @DecimalMin("0.0") BigDecimal precioUnitario,
        @NotNull @DecimalMin("0.0") BigDecimal subtotal) {}
