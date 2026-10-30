package cl.duoc.pedidos360.productos.dto;

import java.util.List;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record DescontarPedidoRequest(@NotNull UUID eventId, @NotNull @Positive Long pedidoId,
        @NotEmpty List<@NotNull @Valid Item> items) {
    public record Item(@NotNull @Positive Long productoId, @NotNull @Positive Integer cantidad) {}
}
