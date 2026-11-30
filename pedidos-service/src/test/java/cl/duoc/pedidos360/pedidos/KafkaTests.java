package cl.duoc.pedidos360.pedidos;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.TopicPartition;
import cl.duoc.pedidos360.pedidos.kafka.*;
import cl.duoc.pedidos360.pedidos.kafka.dto.*;
import cl.duoc.pedidos360.pedidos.kafka.producer.OrderEventPublisher;
import cl.duoc.pedidos360.pedidos.model.*;
import cl.duoc.pedidos360.pedidos.repository.EventoPedidoRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KafkaTests {
    @Test void mapsAllStatesIncludingHistoricalAccent() {
        var mapping = Map.of("CREADO", "OrderCreated", "ACEPTADO", "OrderAccepted",
                "EN_PREPARACION", "OrderPreparing", "DESPACHADO", "OrderDispatched",
                "ENTREGADO", "OrderDelivered", "CANCELADO", "OrderCancelled");
        mapping.forEach((state, type) -> assertEquals(type, OrderEventMapper.eventType(state)));
        assertEquals("OrderPreparing", OrderEventMapper.eventType("EN_PREPARACIÓN"));
    }
    @SuppressWarnings("unchecked")
    @Test void publisherUsesPedidoKeyAndPropagatesFailedConfirmation() {
        KafkaTemplate<String, OrderEvent> template = mock(KafkaTemplate.class);
        var publisher = new OrderEventPublisher(template, "orders.events");
        var event = new OrderEvent("OrderCreated", "id", Instant.now(), "id", "id",
                new OrderEventPayload(7L, "cliente", "NUEVO", "CREADO", BigDecimal.TEN, List.of()));
        var metadata = new RecordMetadata(new TopicPartition("orders.events", 2), 10, 0, 0, 1, 1);
        when(template.send("orders.events", "7", event)).thenReturn(CompletableFuture.completedFuture(
                new SendResult<>(new ProducerRecord<>("orders.events", "7", event), metadata)));
        publisher.publish(event);
        when(template.send("orders.events", "7", event)).thenReturn(CompletableFuture.failedFuture(new RuntimeException("offline")));
        assertThrows(IllegalStateException.class, () -> publisher.publish(event));
    }
    @Test void dispatcherMarksOnlyAfterConfirmationAndKeepsRabbitFlagIndependent() {
        var repo = mock(EventoPedidoRepository.class);
        var loader = mock(OrderEventLoader.class);
        var publisher = mock(OrderEventPublisher.class);
        var pedido = new Pedido(); pedido.setId(1L); pedido.setEstado("CREADO"); pedido.setUsuario("cliente");
        var event = new EventoPedido(UUID.randomUUID(), pedido, "NUEVO");
        when(repo.findTop50ByPublicadoKafkaFalseOrderByTimestampAsc()).thenReturn(List.of(event));
        var dispatcher = new KafkaEventoPedidoDispatcher(repo, loader, publisher);
        doThrow(new IllegalStateException("offline")).when(publisher).publish(any());
        dispatcher.enviarPendientes();
        verify(repo, never()).marcarPublicadoKafka(anyString());
        assertFalse(event.isPublicadoKafka());
        reset(publisher);
        dispatcher.enviarPendientes();
        var order = inOrder(publisher, repo);
        order.verify(publisher).publish(any());
        order.verify(repo).marcarPublicadoKafka(event.getEventId());
        assertTrue(event.isPublicadoKafka());
        assertFalse(event.isEnviado());
    }
}
