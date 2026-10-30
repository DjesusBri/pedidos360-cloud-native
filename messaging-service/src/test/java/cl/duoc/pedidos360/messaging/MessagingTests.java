package cl.duoc.pedidos360.messaging;

import java.time.Instant;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import com.rabbitmq.client.Channel;
import jakarta.validation.Validator;
import org.junit.jupiter.api.*;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.dao.TransientDataAccessResourceException;
import tools.jackson.databind.ObjectMapper;
import cl.duoc.pedidos360.messaging.dto.*;
import cl.duoc.pedidos360.messaging.config.*;
import cl.duoc.pedidos360.messaging.consumer.*;
import cl.duoc.pedidos360.messaging.repository.*;
import cl.duoc.pedidos360.messaging.service.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static cl.duoc.pedidos360.messaging.config.RabbitNames.*;

@SpringBootTest
@ActiveProfiles("test")
class MessagingTests {
    @Autowired ObjectMapper mapper;
    @Autowired Validator validator;
    @Autowired CommandProcessor processor;
    @Autowired CommandResultRepository results;
    @Autowired CommandPublisher publisher;
    @Autowired RabbitConfig config;
    @MockitoBean RabbitTemplate rabbit;

    @BeforeEach void clean() { results.deleteAll(); }
    private MessageEnvelope envelope(String type, String state) {
        return new MessageEnvelope(type, UUID.randomUUID(), Instant.now(), UUID.randomUUID(),
                UUID.randomUUID(), new OrderPayload(1L, "CREADO", state, "cliente"));
    }
    private Message message(MessageEnvelope e) {
        var props = new MessageProperties(); props.setDeliveryTag(42);
        return new Message(mapper.writeValueAsBytes(e), props);
    }

    @Test void consumidorPersisteNotificacionAntesDelAckYDeduplica() throws Exception {
        var e = envelope(MessageEnvelope.EMAIL, "ACEPTADO");
        var channel = mock(Channel.class);
        var handler = new CommandHandler(mapper, validator, processor, 0);
        doAnswer(inv -> { assertEquals(1, results.count()); return null; })
                .when(channel).basicAck(42, false);
        handler.handle(message(e), channel, MessageEnvelope.EMAIL, EMAIL_DLQ);
        handler.handle(message(e), channel, MessageEnvelope.EMAIL, EMAIL_DLQ);
        assertEquals(1, results.count());
        assertEquals("Su pedido fue aceptado.", results.findAll().get(0).getMensaje());
        verify(channel, times(2)).basicAck(42, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
    }

    @Test void payloadInvalidoNackDirectoYTopologiaApuntaADlq() throws Exception {
        var channel = mock(Channel.class);
        var mockProcessor = mock(CommandProcessor.class);
        var props = new MessageProperties(); props.setDeliveryTag(42);
        new CommandHandler(mapper, validator, mockProcessor, 0).handle(
                new Message("{malformed".getBytes(StandardCharsets.UTF_8), props),
                channel, MessageEnvelope.EMAIL, EMAIL_DLQ);
        verify(channel).basicNack(42, false, false);
        verifyNoInteractions(mockProcessor);
        assertEquals(DLX, config.emailQueue().getArguments().get("x-dead-letter-exchange"));
        assertEquals(EMAIL_KEY, config.emailQueue().getArguments().get("x-dead-letter-routing-key"));
        assertEquals(EMAIL_DLQ, config.emailDeadBinding().getDestination());
    }

    @Test void payloadSemanticoInvalidoNoReintenta() throws Exception {
        var e = new MessageEnvelope(MessageEnvelope.EMAIL, UUID.randomUUID(), Instant.now(),
                UUID.randomUUID(), UUID.randomUUID(), new OrderPayload(-1L, "CREADO", "OTRO", ""));
        var channel = mock(Channel.class); var p = mock(CommandProcessor.class);
        new CommandHandler(mapper, validator, p, 0).handle(message(e), channel, MessageEnvelope.EMAIL, EMAIL_DLQ);
        verify(channel).basicNack(42, false, false); verifyNoInteractions(p);
    }

    @Test void errorRecuperableAgotaTresIntentosYNackSinRequeue() throws Exception {
        var e = envelope(MessageEnvelope.EMAIL, "ACEPTADO");
        var channel = mock(Channel.class); var p = mock(CommandProcessor.class);
        doThrow(new TransientDataAccessResourceException("DB unavailable")).when(p).process(e);
        new CommandHandler(mapper, validator, p, 0).handle(message(e), channel, MessageEnvelope.EMAIL, EMAIL_DLQ);
        verify(p, times(3)).process(e);
        verify(channel).basicNack(42, false, false);
        verify(channel, never()).basicAck(anyLong(), anyBoolean());
    }

    @Test void errorRecuperableLuegoExitoAck() throws Exception {
        var e = envelope(MessageEnvelope.EMAIL, "ACEPTADO");
        var channel = mock(Channel.class); var p = mock(CommandProcessor.class);
        doThrow(new TransientDataAccessResourceException("temporary")).doNothing().when(p).process(e);
        new CommandHandler(mapper, validator, p, 0).handle(message(e), channel, MessageEnvelope.EMAIL, EMAIL_DLQ);
        verify(p, times(2)).process(e); verify(channel).basicAck(42, false);
    }

    @Test void falloDeAckNoReejecutaEfectoNiEnviaNack() throws Exception {
        var e = envelope(MessageEnvelope.EMAIL, "ACEPTADO");
        var channel = mock(Channel.class); var p = mock(CommandProcessor.class);
        doThrow(new java.io.IOException("closed")).when(channel).basicAck(42, false);
        assertThrows(java.io.IOException.class, () -> new CommandHandler(mapper, validator, p, 0)
                .handle(message(e), channel, MessageEnvelope.EMAIL, EMAIL_DLQ));
        verify(p, times(1)).process(e);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
    }

    @Test void cocinaYComprobanteSonEfectosPersistentesIdempotentes() {
        var kitchen = envelope(MessageEnvelope.KITCHEN, "ACEPTADO");
        var invoice = envelope(MessageEnvelope.INVOICE, "ENTREGADO");
        processor.process(kitchen); processor.process(kitchen);
        processor.process(invoice); processor.process(invoice);
        assertEquals(2, results.count());
        assertTrue(results.findAll().stream().anyMatch(r -> r.getMensaje().contains("no tributario")));
    }

    @Test void reutilizarEventIdConOtroPayloadEsInvalido() {
        var e = envelope(MessageEnvelope.EMAIL, "ACEPTADO"); processor.process(e);
        var changed = new MessageEnvelope(e.type(), e.eventId(), e.timestamp(), e.traceId(), e.correlationId(),
                new OrderPayload(2L, "CREADO", "ACEPTADO", "cliente"));
        assertThrows(IllegalArgumentException.class, () -> processor.process(changed));
        assertEquals(1, results.count());
    }

    @Test void publicacionConfirmadaEnrutaEmailYCocina() {
        doAnswer(inv -> {
            CorrelationData data = inv.getArgument(3);
            data.getFuture().complete(new CorrelationData.Confirm(true, null));
            return null;
        }).when(rabbit).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        publisher.publishOrder(envelope(MessageEnvelope.ORDER_CHANGED, "ACEPTADO"));
        verify(rabbit).send(eq(DIRECT), eq(EMAIL_KEY), any(Message.class), any(CorrelationData.class));
        verify(rabbit).send(eq(DIRECT), eq(KITCHEN_KEY), any(Message.class), any(CorrelationData.class));
        verify(rabbit, never()).send(eq(DIRECT), eq(INVOICE_KEY), any(Message.class), any(CorrelationData.class));
    }

    @Test void brokerNackNoConfirmaEntregaHttp() {
        doAnswer(inv -> {
            CorrelationData data = inv.getArgument(3);
            data.getFuture().complete(new CorrelationData.Confirm(false, "rejected"));
            return null;
        }).when(rabbit).send(anyString(), anyString(), any(Message.class), any(CorrelationData.class));
        assertThrows(org.springframework.amqp.AmqpException.class,
                () -> publisher.publishOrder(envelope(MessageEnvelope.ORDER_CHANGED, "ACEPTADO")));
    }

    @Test void bindingsTopicYDlqSonIndependientes() {
        assertEquals("topic", config.commandTopic().getType());
        assertEquals(EMAIL_PATTERN, config.emailTopicBinding().getRoutingKey());
        assertEquals(KITCHEN_PATTERN, config.kitchenTopicBinding().getRoutingKey());
        assertEquals(INVOICE_PATTERN, config.invoiceTopicBinding().getRoutingKey());
        assertEquals(KITCHEN_DLQ, config.kitchenDeadBinding().getDestination());
        assertEquals(INVOICE_DLQ, config.invoiceDeadBinding().getDestination());
    }

    @Test void consumidoresConcurrentesGuardanUnSoloResultado() throws Exception {
        var e = envelope(MessageEnvelope.EMAIL, "ACEPTADO");
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Void> call = () -> {
            start.await();
            try { processor.process(e); }
            catch (org.springframework.dao.DataIntegrityViolationException collision) { processor.process(e); }
            return null;
        };
        try {
            var a = pool.submit(call); var b = pool.submit(call); start.countDown();
            a.get(10, java.util.concurrent.TimeUnit.SECONDS);
            b.get(10, java.util.concurrent.TimeUnit.SECONDS);
        } finally { pool.shutdownNow(); }
        assertEquals(1, results.count());
    }
}
