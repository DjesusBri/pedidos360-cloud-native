package cl.duoc.pedidos360.report;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;
import org.apache.kafka.clients.consumer.*;
import org.apache.kafka.clients.producer.*;
import org.apache.kafka.common.*;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.serialization.*;
import org.springframework.kafka.core.*;
import org.springframework.kafka.listener.MessageListenerContainer;
import org.springframework.kafka.support.SendResult;
import org.springframework.kafka.support.serializer.*;
import cl.duoc.pedidos360.report.kafka.KafkaConsumerConfig;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class KafkaFailureTests {
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Test void retriesTwiceThenPublishesConfirmedDlt() {
        KafkaTemplate<String, Object> template = mock(KafkaTemplate.class);
        ProducerFactory<String, Object> factory = mock(ProducerFactory.class);
        when(template.getProducerFactory()).thenReturn(factory);
        when(factory.getConfigurationProperties()).thenReturn(Map.of("delivery.timeout.ms", 1000));
        String dlt = "orders.events.report.DLT";
        when(template.send(any(ProducerRecord.class))).thenAnswer(invocation -> {
            ProducerRecord<String, Object> sent = invocation.getArgument(0);
            return CompletableFuture.completedFuture(new SendResult<>(sent,
                    new RecordMetadata(new TopicPartition(dlt, 0), 1, 0, 0, 1, 1)));
        });
        var handler = new KafkaConsumerConfig().kafkaErrorHandler(template, dlt);
        Consumer consumer = mock(Consumer.class);
        when(consumer.partitionsFor(eq(dlt), any(java.time.Duration.class)))
                .thenReturn(List.of(new PartitionInfo(dlt, 0, null, new Node[0], new Node[0])));
        var container = mock(MessageListenerContainer.class);
        var record = new ConsumerRecord<>("orders.events", 0, 5, "1", Events.event("retry", "OrderCreated", "CREADO", 0));
        var error = new IllegalStateException("database temporarily unavailable");
        assertFalse(handler.handleOne(error, record, consumer, container));
        assertFalse(handler.handleOne(error, record, consumer, container));
        assertTrue(handler.handleOne(error, record, consumer, container));
        verify(template, times(1)).send(argThat((ProducerRecord<String, Object> sent) ->
                dlt.equals(sent.topic()) && "1".equals(sent.key()) && sent.partition() == 0));
        when(template.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("DLT unavailable")));
        var invalid = new ConsumerRecord<>("orders.events", 0, 6, "1", record.value());
        assertFalse(handler.handleOne(new IllegalArgumentException("invalid payload"), invalid, consumer, container),
                "Failed DLT publication must not recover/commit the input record");
    }
    @Test void typedJsonIgnoresForeignTypeHeadersAndDltKeepsRawBytes() {
        var serializer = new JacksonJsonSerializer<OrderEvent>().noTypeInfo();
        var event = Events.event("json", "OrderCreated", "CREADO", 0);
        var headers = new RecordHeaders();
        byte[] bytes = serializer.serialize("orders.events", headers, event);
        assertNull(headers.lastHeader("__TypeId__"));
        headers.add("__TypeId__", "untrusted.Class".getBytes(java.nio.charset.StandardCharsets.UTF_8));
        var deserializer = new JacksonJsonDeserializer<>(OrderEvent.class, false);
        assertEquals(event, deserializer.deserialize("orders.events", headers, bytes));
        Map<Class<?>, Serializer<?>> delegates = new LinkedHashMap<>();
        delegates.put(byte[].class, new ByteArraySerializer());
        delegates.put(Object.class, serializer);
        var dltSerializer = new DelegatingByTypeSerializer(delegates, true);
        byte[] malformed = "{broken".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertArrayEquals(malformed, dltSerializer.serialize("dlt", malformed));
    }
}
