package cl.duoc.pedidos360.kafkaadmin.dto;
import java.util.Map;
import jakarta.validation.constraints.*;
public record TopicConfigRequest(@NotEmpty Map<@NotBlank String, @NotBlank String> configs) {}
