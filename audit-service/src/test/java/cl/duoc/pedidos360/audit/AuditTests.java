package cl.duoc.pedidos360.audit;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import cl.duoc.pedidos360.audit.kafka.*;
import cl.duoc.pedidos360.audit.repository.AuditRepository;
import cl.duoc.pedidos360.audit.service.AuditService;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
class AuditTests {
    @Autowired OrderEventConsumer consumer;
    @Autowired AuditRepository repository;
    @Autowired AuditService service;
    @MockitoBean AuditTimelinePublisher publisher;
    @BeforeEach void clean() { repository.deleteAll(); }
    @Test void persistsPublishesAndDeduplicates() {
        var event = Events.event("a", "OrderCreated", "CREADO", 0);
        var record = new ConsumerRecord<>("orders.events", 0, 1, "1", event);
        consumer.consume(record); consumer.consume(record);
        assertEquals(1, repository.count());
        assertTrue(repository.findById("a").orElseThrow().isTimelinePublished());
        assertEquals("CREADO", service.timeline(1L).get(0).estadoNuevo());
        verify(publisher, times(1)).publish(any());
    }
    @Test void failedPublicationResumesWithoutDuplicateDatabaseRecord() {
        doThrow(new IllegalStateException("broker unavailable")).doNothing().when(publisher).publish(any());
        var record = new ConsumerRecord<>("orders.events", 0, 1, "1", Events.event("b", "OrderAccepted", "ACEPTADO", 1));
        assertThrows(IllegalStateException.class, () -> consumer.consume(record));
        assertEquals(1, repository.count());
        assertFalse(repository.findById("b").orElseThrow().isTimelinePublished());
        consumer.consume(record);
        assertTrue(repository.findById("b").orElseThrow().isTimelinePublished());
        assertEquals(1, repository.count());
    }
    @Test void invalidKeyAndConflictingEventIdAreRejected() {
        var first = Events.event("c", "OrderCreated", "CREADO", 0);
        assertThrows(IllegalArgumentException.class, () ->
            consumer.consume(new ConsumerRecord<>("orders.events", 0, 0, "other", first)));
        assertEquals(0, repository.count());
        consumer.consume(new ConsumerRecord<>("orders.events", 0, 0, "1", first));
        assertThrows(IllegalArgumentException.class, () -> consumer.consume(new ConsumerRecord<>(
            "orders.events", 0, 1, "1", Events.event("c", "OrderDelivered", "ENTREGADO", 60))));
        assertEquals(1, repository.count());
    }
}
