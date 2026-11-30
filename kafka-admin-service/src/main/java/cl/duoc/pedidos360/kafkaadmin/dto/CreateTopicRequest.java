package cl.duoc.pedidos360.kafkaadmin.dto;
import java.util.Map;
import jakarta.validation.constraints.*;
public record CreateTopicRequest(
    @NotBlank @Size(max = 249) @Pattern(regexp = "[a-zA-Z0-9._-]+") String name,
    @Min(1) int partitions, @Min(1) short replicationFactor,
    Map<@NotBlank String, @NotBlank String> configs) {}
