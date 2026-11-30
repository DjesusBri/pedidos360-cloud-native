package cl.duoc.pedidos360.pedidos;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import cl.duoc.pedidos360.pedidos.dto.*;
import cl.duoc.pedidos360.pedidos.model.*;
import cl.duoc.pedidos360.pedidos.repository.*;
import cl.duoc.pedidos360.pedidos.service.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
@ActiveProfiles("test")
class PedidoEstadoTests {
    @Autowired org.springframework.test.web.servlet.MockMvc mvc;
    @Autowired PedidoService service;
    @Autowired PedidoRepository pedidos;
    @Autowired EventoPedidoRepository eventos;
    @MockitoBean ProductoClientService productos;

    @BeforeEach void clean() { eventos.deleteAll(); pedidos.deleteAll(); }

    private Pedido crear() {
        var producto = new ProductoResponse();
        producto.setId(1L); producto.setNombre("Producto"); producto.setStock(20);
        producto.setPrecio(BigDecimal.TEN);
        when(productos.obtenerProducto(1L)).thenReturn(producto);
        var item = new ItemPedidoRequest(); item.setProductoId(1L); item.setCantidad(2);
        var request = new CrearPedidoRequest(); request.setUsuario("cliente"); request.setItems(List.of(item));
        return service.crearPedido(request);
    }

    @Test void crearNoDescuentaStockYRegistraEvento() {
        var pedido = crear();
        assertEquals("CREADO", pedido.getEstado());
        verify(productos, never()).descontarPedido(any(), any());
        assertEquals(1, eventos.count());
    }

    @Test void kafkaConfirmationSurvivesStaleRabbitDispatcherSave() {
        crear();
        var stale = eventos.findTop50ByEnviadoFalseOrderByTimestampAsc().get(0);
        eventos.marcarPublicadoKafka(stale.getEventId());
        stale.marcarEnviado();
        eventos.save(stale);
        var fresh = eventos.findById(stale.getEventId()).orElseThrow();
        assertTrue(fresh.isPublicadoKafka());
        assertTrue(fresh.isEnviado());
    }

    @Test void flujoHttpDeEstadosSerializaPedidoYRespetaErrores() throws Exception {
        var pedido = crear();
        for (String estado : List.of("ACEPTADO", "EN_PREPARACION", "DESPACHADO", "ENTREGADO")) {
            mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                    .put("/api/pedidos/" + pedido.getId() + "/estado")
                    .contentType("application/json")
                    .content("{\"estado\":\"" + estado + "\",\"eventId\":\"" + UUID.randomUUID() + "\"}"))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isOk())
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.estado").value(estado));
        }
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                .put("/api/pedidos/" + pedido.getId() + "/estado")
                .contentType("application/json")
                .content("{\"estado\":\"CANCELADO\",\"eventId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isConflict());
    }

    @Test void aceptarDescuentaUnaVezYRepetirEventoNoRetrocede() {
        var pedido = crear();
        var eventId = UUID.randomUUID();
        service.cambiarEstado(pedido.getId(), "ACEPTADO", eventId);
        service.cambiarEstado(pedido.getId(), "ACEPTADO", eventId);
        service.cambiarEstado(pedido.getId(), "EN_PREPARACION", UUID.randomUUID());
        service.cambiarEstado(pedido.getId(), "ACEPTADO", eventId);
        verify(productos, times(1)).descontarPedido(any(), any());
        assertEquals("EN_PREPARACION", pedidos.findById(pedido.getId()).orElseThrow().getEstado());
        assertEquals(3, eventos.count());
    }

    @Test void noPermiteDespacharSinAceptar() {
        var pedido = crear();
        var ex = assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstado(pedido.getId(), "DESPACHADO", UUID.randomUUID()));
        assertEquals(409, ex.getStatusCode().value());
        assertEquals("CREADO", pedidos.findById(pedido.getId()).orElseThrow().getEstado());
        verify(productos, never()).descontarPedido(any(), any());
    }

    @Test void flujoCompletoYEstadosFinales() {
        var pedido = crear();
        for (String estado : List.of("ACEPTADO", "EN_PREPARACION", "DESPACHADO", "ENTREGADO")) {
            assertEquals(estado, service.cambiarEstado(pedido.getId(), estado, UUID.randomUUID()).orElseThrow().getEstado());
        }
        assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstado(pedido.getId(), "CANCELADO", UUID.randomUUID()));
        verify(productos, times(1)).descontarPedido(any(), any());
    }

    @Test void cancelarEsFinalYNoDescuenta() {
        var pedido = crear();
        service.cambiarEstado(pedido.getId(), "CANCELADO", UUID.randomUUID());
        assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstado(pedido.getId(), "ACEPTADO", UUID.randomUUID()));
        verify(productos, never()).descontarPedido(any(), any());
    }

    @Test void errorDeStockRevierteEstadoYEvento() {
        var pedido = crear();
        doThrow(new IllegalStateException("sin stock")).when(productos).descontarPedido(any(), any());
        assertThrows(IllegalStateException.class,
                () -> service.cambiarEstado(pedido.getId(), "ACEPTADO", UUID.randomUUID()));
        assertEquals("CREADO", pedidos.findById(pedido.getId()).orElseThrow().getEstado());
        assertEquals(1, eventos.count());
    }

    @Test void rechazaReutilizacionDeEventIdConOtroEstado() {
        var pedido = crear(); var eventId = UUID.randomUUID();
        service.cambiarEstado(pedido.getId(), "ACEPTADO", eventId);
        assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstado(pedido.getId(), "CANCELADO", eventId));
    }

    @Test void permiteEstadoHistoricoAcentuadoSinMigrarFilas() {
        var pedido = crear(); pedido.setEstado("EN_PREPARACIÓN"); pedidos.save(pedido);
        assertEquals("DESPACHADO", service.cambiarEstado(
                pedido.getId(), "DESPACHADO", UUID.randomUUID()).orElseThrow().getEstado());
    }
}
