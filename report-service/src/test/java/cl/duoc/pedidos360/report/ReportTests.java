package cl.duoc.pedidos360.report;
import java.math.BigDecimal;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import cl.duoc.pedidos360.report.kafka.*;
import cl.duoc.pedidos360.report.repository.*;
import cl.duoc.pedidos360.report.service.ReportService;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class ReportTests {
    @Autowired OrderEventConsumer consumer;
    @Autowired ReportService service;
    @Autowired ReportOrderRepository orders;
    @Autowired ProcessedEventRepository processed;
    @BeforeEach void clean() { processed.deleteAll(); orders.deleteAll(); }
    private void send(String id, String type, String state, long seconds) {
        consumer.consume(new ConsumerRecord<>("orders.events", 0, seconds, "1", Events.event(id, type, state, seconds)));
    }
    @Test void createsUpdatesAndDeduplicatesPersistentProjection() {
        send("created", "OrderCreated", "CREADO", 0);
        assertEquals(1, service.resumen().cantidadPedidos());
        assertEquals(0, service.resumen().ventasTotales().signum());
        send("accepted", "OrderAccepted", "ACEPTADO", 10);
        assertEquals("ACEPTADO", orders.findById(1L).orElseThrow().getEstado());
        send("delivered", "OrderDelivered", "ENTREGADO", 120);
        send("delivered", "OrderDelivered", "ENTREGADO", 120);
        assertEquals(3, processed.count());
        assertEquals(0, new BigDecimal("20").compareTo(service.resumen().ventasTotales()));
        assertEquals(2, service.topProductos().get(0).cantidad());
        assertEquals(120, service.leadTime().promedioSegundos());
        assertEquals(1, service.ventasPorHora().get(0).pedidos());
    }
    @Test void lateCreationCompletesLeadTimeWithoutRegressingDeliveredState() {
        send("d", "OrderDelivered", "ENTREGADO", 60);
        assertEquals(0, service.leadTime().pedidosConMedicion());
        send("c", "OrderCreated", "CREADO", 0);
        assertEquals("ENTREGADO", service.estados().get(0).estado());
        assertEquals(60, service.leadTime().promedioSegundos());
    }
    @Test void cancelledOrdersAreNotSalesAndConflictingIdsAreRejected() {
        send("c", "OrderCreated", "CREADO", 0);
        send("x", "OrderCancelled", "CANCELADO", 60);
        assertEquals(0, service.resumen().ventasTotales().signum());
        assertTrue(service.topProductos().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> send("x", "OrderDelivered", "ENTREGADO", 60));
        assertEquals("CANCELADO", service.estados().get(0).estado());
        assertEquals(2, processed.count());
    }
}
