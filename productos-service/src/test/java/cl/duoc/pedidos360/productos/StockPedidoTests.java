package cl.duoc.pedidos360.productos;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import cl.duoc.pedidos360.productos.dto.DescontarPedidoRequest;
import cl.duoc.pedidos360.productos.model.Producto;
import cl.duoc.pedidos360.productos.repository.*;
import cl.duoc.pedidos360.productos.service.StockPedidoService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class StockPedidoTests {
    @Autowired StockPedidoService service;
    @Autowired ProductoRepository productos;
    @Autowired DescuentoPedidoRepository descuentos;
    @BeforeEach void clean() { descuentos.deleteAll(); productos.deleteAll(); }
    private Producto producto(int stock) {
        var p = new Producto(); p.setNombre("Prueba"); p.setPrecio(BigDecimal.TEN); p.setStock(stock);
        return productos.save(p);
    }

    @Test void mismoEventIdDescuentaUnaVezConRegistroPersistido() {
        var p = producto(10);
        var request = new DescontarPedidoRequest(UUID.randomUUID(), 1L,
                List.of(new DescontarPedidoRequest.Item(p.getId(), 3)));
        service.descontar(request);
        service.descontar(request);
        assertEquals(7, productos.findById(p.getId()).orElseThrow().getStock());
        assertEquals(1, descuentos.count());
        assertEquals(request.eventId().toString(), descuentos.findById(1L).orElseThrow().getEventId());
    }

    @Test void otroEventIdDelMismoPedidoTampocoDuplicaDescuento() {
        var p = producto(10);
        var items = List.of(new DescontarPedidoRequest.Item(p.getId(), 2));
        service.descontar(new DescontarPedidoRequest(UUID.randomUUID(), 1L, items));
        service.descontar(new DescontarPedidoRequest(UUID.randomUUID(), 1L, items));
        assertEquals(8, productos.findById(p.getId()).orElseThrow().getStock());
    }

    @Test void stockInsuficienteNoDejaDescuentosParciales() {
        var p1 = producto(10); var p2 = producto(1);
        var request = new DescontarPedidoRequest(UUID.randomUUID(), 1L,
                List.of(new DescontarPedidoRequest.Item(p1.getId(), 2),
                        new DescontarPedidoRequest.Item(p2.getId(), 2)));
        assertThrows(ResponseStatusException.class, () -> service.descontar(request));
        assertEquals(10, productos.findById(p1.getId()).orElseThrow().getStock());
        assertEquals(1, productos.findById(p2.getId()).orElseThrow().getStock());
        assertEquals(0, descuentos.count());
    }

    @Test void rechazaEventIdDeOtroPedidoYPayloadDistinto() {
        var p = producto(10); var id = UUID.randomUUID();
        service.descontar(new DescontarPedidoRequest(id, 1L,
                List.of(new DescontarPedidoRequest.Item(p.getId(), 2))));
        assertThrows(ResponseStatusException.class, () -> service.descontar(
                new DescontarPedidoRequest(id, 2L, List.of(new DescontarPedidoRequest.Item(p.getId(), 2)))));
        assertThrows(ResponseStatusException.class, () -> service.descontar(
                new DescontarPedidoRequest(id, 1L, List.of(new DescontarPedidoRequest.Item(p.getId(), 3)))));
    }

    @org.junit.jupiter.api.RepeatedTest(10) void aceptacionesConcurrentesNoDuplicanDescuento() throws Exception {
        var p = producto(3);
        var request = new DescontarPedidoRequest(UUID.randomUUID(), 1L,
                List.of(new DescontarPedidoRequest.Item(p.getId(), 3)));
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Void> call = () -> {
            start.await();
            try { service.descontar(request); }
            catch (org.springframework.dao.DataIntegrityViolationException collision) {
                service.descontar(request); // nueva transaccion ve el registro confirmado
            }
            return null;
        };
        try {
            var a = pool.submit(call); var b = pool.submit(call); start.countDown();
            a.get(10, java.util.concurrent.TimeUnit.SECONDS);
            b.get(10, java.util.concurrent.TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
        assertEquals(0, productos.findById(p.getId()).orElseThrow().getStock());
        assertEquals(1, descuentos.count());
    }
}
