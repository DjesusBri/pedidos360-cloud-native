package cl.duoc.pedidos360.pedidos;

import java.util.List;
import java.util.UUID;
import cl.duoc.pedidos360.pedidos.model.*;
import cl.duoc.pedidos360.pedidos.repository.EventoPedidoRepository;
import cl.duoc.pedidos360.pedidos.service.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventoPedidoDispatcherTests {
    @Test void conservaPendienteSiMessagingNoRespondeYReenviaMismoId() {
        var repository = mock(EventoPedidoRepository.class);
        var client = mock(MessagingClientService.class);
        var pedido = new Pedido(); pedido.setId(1L); pedido.setEstado("ACEPTADO"); pedido.setUsuario("cliente");
        var evento = new EventoPedido(UUID.randomUUID(), pedido, "CREADO");
        when(repository.findTop50ByEnviadoFalseOrderByTimestampAsc()).thenReturn(List.of(evento));
        doThrow(new IllegalStateException()).doNothing().when(client).enviar(evento);
        var dispatcher = new EventoPedidoDispatcher(repository, client);
        dispatcher.enviarPendientes();
        assertFalse(evento.isEnviado());
        dispatcher.enviarPendientes();
        assertTrue(evento.isEnviado());
        verify(client, times(2)).enviar(evento);
        verify(repository, times(1)).save(evento);
    }
}
