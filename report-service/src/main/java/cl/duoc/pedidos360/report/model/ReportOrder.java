package cl.duoc.pedidos360.report.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;

@Entity
@Table(name = "report_orders")
public class ReportOrder {
    @Id private Long pedidoId;
    @Version private Long version;
    private String usuario;
    private String estado;
    @Column(precision = 19, scale = 2) private BigDecimal total;
    private Instant createdAt;
    private Instant deliveredAt;
    private Instant updatedAt;
    @ElementCollection
    @CollectionTable(name = "report_order_items", joinColumns = @JoinColumn(name = "pedido_id"))
    private List<ReportItem> items = new ArrayList<>();
    protected ReportOrder() {}
    public ReportOrder(Long pedidoId) { this.pedidoId = pedidoId; }
    public void apply(OrderEvent event) {
        if ("OrderCreated".equals(event.type()) && (createdAt == null || event.timestamp().isBefore(createdAt))) {
            createdAt = event.timestamp();
        }
        if ("OrderDelivered".equals(event.type()) && (deliveredAt == null || event.timestamp().isBefore(deliveredAt))) {
            deliveredAt = event.timestamp();
        }
        if (updatedAt == null || event.timestamp().isAfter(updatedAt)
                || (event.timestamp().equals(updatedAt) && rank(event.payload().estadoNuevo()) > rank(estado))) {
            usuario = event.payload().usuario(); estado = event.payload().estadoNuevo();
            total = event.payload().total(); updatedAt = event.timestamp();
            items.clear();
            event.payload().items().forEach(item -> items.add(new ReportItem(item)));
        }
    }
    private int rank(String state) {
        return switch (state) {
            case "CREADO" -> 0; case "ACEPTADO" -> 1; case "EN_PREPARACION" -> 2;
            case "DESPACHADO" -> 3; case "ENTREGADO" -> 4; case "CANCELADO" -> 5;
            default -> -1;
        };
    }
    public Long getPedidoId() { return pedidoId; }
    public String getEstado() { return estado; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public List<ReportItem> getItems() { return items; }
}
