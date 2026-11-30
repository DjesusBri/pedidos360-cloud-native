package cl.duoc.pedidos360.report.model;
import jakarta.persistence.*;
import java.math.BigDecimal;
import cl.duoc.pedidos360.report.kafka.dto.OrderItemEvent;
@Embeddable
public class ReportItem {
    private Long productoId;
    private String nombre;
    private int cantidad;
    @Column(precision = 19, scale = 2) private BigDecimal subtotal;
    protected ReportItem() {}
    public ReportItem(OrderItemEvent item) {
        productoId = item.productoId(); nombre = item.nombre();
        cantidad = item.cantidad(); subtotal = item.subtotal();
    }
    public Long getProductoId() { return productoId; }
    public String getNombre() { return nombre; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getSubtotal() { return subtotal; }
}
