package cl.duoc.pedidos360.pedidos.kafka.dto;

import java.time.Instant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

public record OrderEvent(@NotBlank String type, @NotBlank @Size(max = 100) String eventId,
        @NotNull Instant timestamp, @NotBlank @Size(max = 100) String traceId,
        @NotBlank @Size(max = 100) String correlationId, @NotNull @Valid OrderEventPayload payload) {}
