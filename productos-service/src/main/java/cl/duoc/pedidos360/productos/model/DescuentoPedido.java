package cl.duoc.pedidos360.productos.model;

import jakarta.persistence.*;

@Entity
@Table(name = "descuentos_pedido", uniqueConstraints = @UniqueConstraint(columnNames = "eventId"))
public class DescuentoPedido implements org.springframework.data.domain.Persistable<Long> {
    @Id
    private Long pedidoId;
    @Column(nullable = false, length = 36)
    private String eventId;
    @Column(nullable = false, length = 64)
    private String huella;

    protected DescuentoPedido() {}
    public DescuentoPedido(Long pedidoId, String eventId, String huella) {
        this.pedidoId = pedidoId;
        this.eventId = eventId;
        this.huella = huella;
    }
    public String getEventId() { return eventId; }
    public String getHuella() { return huella; }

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
    @Override public Long getId() { return pedidoId; }
}
