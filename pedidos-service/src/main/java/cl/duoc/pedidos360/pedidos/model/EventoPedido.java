package cl.duoc.pedidos360.pedidos.model;

import java.time.Instant;
import java.util.UUID;
import jakarta.persistence.*;

@Entity
@Table(name = "pedido_eventos_pendientes")
public class EventoPedido {
    @Id
    private String eventId;
    private Long pedidoId;
    private String estadoAnterior;
    private String estadoNuevo;
    private String usuario;
    private Instant timestamp;
    private boolean enviado;
    // Solo se actualiza mediante la consulta dedicada: un save del dispatcher
    // HTTP con una entidad antigua no debe revertir la confirmacion Kafka.
    @Column(nullable = false, columnDefinition = "boolean default false", updatable = false)
    private boolean publicadoKafka;

    protected EventoPedido() {}
    public EventoPedido(UUID eventId, Pedido pedido, String anterior) {
        this.eventId = eventId.toString();
        this.pedidoId = pedido.getId();
        this.estadoAnterior = anterior;
        this.estadoNuevo = pedido.getEstado();
        this.usuario = pedido.getUsuario();
        this.timestamp = Instant.now();
    }
    public String getEventId() { return eventId; }
    public Long getPedidoId() { return pedidoId; }
    public String getEstadoAnterior() { return estadoAnterior; }
    public String getEstadoNuevo() { return estadoNuevo; }
    public String getUsuario() { return usuario; }
    public Instant getTimestamp() { return timestamp; }
    public boolean isEnviado() { return enviado; }
    public void marcarEnviado() { enviado = true; }
    public boolean isPublicadoKafka() { return publicadoKafka; }
    public void marcarPublicadoKafka() { publicadoKafka = true; }
}
