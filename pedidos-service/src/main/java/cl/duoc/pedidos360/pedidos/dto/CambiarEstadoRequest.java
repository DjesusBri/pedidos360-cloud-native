package cl.duoc.pedidos360.pedidos.dto;

import java.util.UUID;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CambiarEstadoRequest(@NotBlank String estado, @NotNull UUID eventId) {}
