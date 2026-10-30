package cl.duoc.pedidos360.messaging.model;

import java.time.Instant;
import jakarta.persistence.*;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;

@Entity
@Table(name = "messaging_command_results")
public class CommandResult implements org.springframework.data.domain.Persistable<String> {
    @Id
    @Column(length = 100)
    private String id;
    private String eventId;
    private String type;
    private Long pedidoId;
    private String usuario;
    private String estado;
    private String mensaje;
    private String traceId;
    private Instant processedAt;
    @Column(length = 64, nullable = false)
    private String fingerprint;

    protected CommandResult() {}
    public CommandResult(MessageEnvelope command, String mensaje, String fingerprint) {
        this.id = command.eventId() + ":" + command.type();
        this.eventId = command.eventId().toString();
        this.type = command.type();
        this.pedidoId = command.payload().pedidoId();
        this.usuario = command.payload().usuario();
        this.estado = command.payload().estadoNuevo();
        this.mensaje = mensaje;
        this.traceId = command.traceId().toString();
        this.processedAt = Instant.now();
        this.fingerprint = fingerprint;
    }
    public String getId() { return id; }
    public String getEventId() { return eventId; }
    public String getType() { return type; }
    public Long getPedidoId() { return pedidoId; }
    public String getUsuario() { return usuario; }
    public String getEstado() { return estado; }
    public String getMensaje() { return mensaje; }
    public String getTraceId() { return traceId; }
    public Instant getProcessedAt() { return processedAt; }
    @com.fasterxml.jackson.annotation.JsonIgnore
    public String getFingerprint() { return fingerprint; }

    // Un registro recien construido usa INSERT, nunca MERGE sobre un ganador concurrente.
    @Transient
    private boolean newRecord = true;

    @PostLoad
    @PostPersist
    private void markPersisted() { newRecord = false; }
    @Override
    @Transient
    @com.fasterxml.jackson.annotation.JsonIgnore
    public boolean isNew() { return newRecord; }
}
