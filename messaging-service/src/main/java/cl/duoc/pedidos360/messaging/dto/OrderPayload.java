package cl.duoc.pedidos360.messaging.dto;

import jakarta.validation.constraints.*;

public record OrderPayload(@NotNull @Positive Long pedidoId,
        @NotBlank String estadoAnterior,
        @NotBlank @Pattern(regexp = "CREADO|ACEPTADO|EN_PREPARACION|DESPACHADO|ENTREGADO|CANCELADO") String estadoNuevo,
        @NotBlank @Size(max = 255) String usuario) {}
