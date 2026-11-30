package cl.duoc.pedidos360.report.service;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;
import cl.duoc.pedidos360.report.kafka.EventFingerprint;
import cl.duoc.pedidos360.report.model.*;
import cl.duoc.pedidos360.report.repository.*;
import cl.duoc.pedidos360.report.dto.ReportDtos.*;

@Service
public class ReportService {
    private final ReportOrderRepository orders;
    private final ProcessedEventRepository processed;
    private final EntityManager em;
    private final EventFingerprint fingerprint;
    public ReportService(ReportOrderRepository orders, ProcessedEventRepository processed,
            EntityManager em, EventFingerprint fingerprint) {
        this.orders = orders; this.processed = processed; this.em = em; this.fingerprint = fingerprint;
    }
    @Transactional
    public void process(OrderEvent event) {
        String hash = fingerprint.of(event);
        var prior = processed.findById(event.eventId());
        if (prior.isPresent()) {
            if (!prior.get().getFingerprint().equals(hash)) {
                throw new IllegalArgumentException("eventId reutilizado con contenido diferente");
            }
            return;
        }
        var order = orders.findById(event.payload().pedidoId()).orElse(null);
        if (order == null) {
            order = new ReportOrder(event.payload().pedidoId());
            order.apply(event);
            em.persist(order);
        } else { order.apply(event); }
        em.persist(new ProcessedEvent(event.eventId(), hash));
        em.flush();
    }
    private List<ReportOrder> delivered() {
        return orders.findAll().stream().filter(o -> "ENTREGADO".equals(o.getEstado())).toList();
    }
    @Transactional(readOnly = true)
    public Resumen resumen() {
        var all = orders.findAll();
        var sales = all.stream().filter(o -> "ENTREGADO".equals(o.getEstado())).toList();
        return new Resumen(sales.stream().map(ReportOrder::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add),
                all.size(), sales.size());
    }
    @Transactional(readOnly = true)
    public List<VentaHora> ventasPorHora() {
        return delivered().stream().collect(Collectors.groupingBy(
            o -> o.getDeliveredAt().truncatedTo(ChronoUnit.HOURS), TreeMap::new, Collectors.toList()))
            .entrySet().stream().map(e -> new VentaHora(e.getKey(), e.getValue().stream()
                .map(ReportOrder::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add), e.getValue().size())).toList();
    }
    @Transactional(readOnly = true)
    public List<Estado> estados() {
        return orders.findAll().stream().collect(Collectors.groupingBy(
            ReportOrder::getEstado, TreeMap::new, Collectors.counting()))
            .entrySet().stream().map(e -> new Estado(e.getKey(), e.getValue())).toList();
    }
    @Transactional(readOnly = true)
    public List<TopProducto> topProductos() {
        Map<Long, TopProducto> totals = new HashMap<>();
        for (var order : delivered()) for (var item : order.getItems()) {
            var previous = totals.getOrDefault(item.getProductoId(),
                    new TopProducto(item.getProductoId(), item.getNombre(), 0, BigDecimal.ZERO));
            totals.put(item.getProductoId(), new TopProducto(item.getProductoId(), item.getNombre(),
                    previous.cantidad() + item.getCantidad(), previous.ventas().add(item.getSubtotal())));
        }
        return totals.values().stream().sorted(Comparator.comparingLong(TopProducto::cantidad).reversed()
                .thenComparing(TopProducto::productoId)).limit(10).toList();
    }
    @Transactional(readOnly = true)
    public LeadTime leadTime() {
        var seconds = delivered().stream().filter(o -> o.getCreatedAt() != null && o.getDeliveredAt() != null
                && !o.getDeliveredAt().isBefore(o.getCreatedAt()))
                .mapToLong(o -> Duration.between(o.getCreatedAt(), o.getDeliveredAt()).getSeconds())
                .summaryStatistics();
        return new LeadTime(seconds.getCount(), seconds.getAverage());
    }
}
