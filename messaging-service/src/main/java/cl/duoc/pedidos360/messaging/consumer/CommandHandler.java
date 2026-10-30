package cl.duoc.pedidos360.messaging.consumer;

import java.io.IOException;
import com.rabbitmq.client.Channel;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;
import cl.duoc.pedidos360.messaging.service.CommandProcessor;

@Component
public class CommandHandler {
    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);
    public static final int MAX_ATTEMPTS = 3;
    private final ObjectMapper mapper;
    private final Validator validator;
    private final CommandProcessor processor;
    private final long retryDelay;

    public CommandHandler(ObjectMapper mapper, Validator validator, CommandProcessor processor,
            @Value("${messaging.retry.delay-ms:2000}") long retryDelay) {
        this.mapper = mapper;
        this.validator = validator;
        this.processor = processor;
        this.retryDelay = retryDelay;
    }

    public void handle(Message message, Channel channel, String expectedType, String dlq) throws IOException {
        long tag = message.getMessageProperties().getDeliveryTag();
        MessageEnvelope envelope;
        log.info("Recepcion type={} deliveryTag={}", expectedType, tag);
        try {
            envelope = mapper.readValue(message.getBody(), MessageEnvelope.class);
            if (envelope == null || !validator.validate(envelope).isEmpty()
                    || !expectedType.equals(envelope.type())) {
                throw new IllegalArgumentException("Envelope o payload invalido");
            }
        } catch (RuntimeException ex) {
            reject(channel, tag, dlq, "Mensaje mal formado", null);
            return;
        }
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            log.info("Intento {}/{} eventId={} traceId={}", attempt, MAX_ATTEMPTS,
                    envelope.eventId(), envelope.traceId());
            try {
                processor.process(envelope);
            } catch (DataAccessException ex) {
                log.warn("Error recuperable eventId={} intento={} clase={}",
                        envelope.eventId(), attempt, ex.getClass().getSimpleName());
                if (attempt == MAX_ATTEMPTS) {
                    reject(channel, tag, dlq, "Reintentos agotados", envelope);
                    return;
                }
                try {
                    Thread.sleep(retryDelay);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    reject(channel, tag, dlq, "Interrumpido", envelope);
                    return;
                }
                continue;
            } catch (RuntimeException ex) {
                reject(channel, tag, dlq, "Error no recuperable: " + ex.getClass().getSimpleName(), envelope);
                return;
            }
            // Nunca reintentar el efecto ni enviar NACK por un fallo al transmitir el ACK.
            log.info("Exito eventId={} type={}", envelope.eventId(), expectedType);
            channel.basicAck(tag, false);
            log.info("ACK eventId={} deliveryTag={}", envelope.eventId(), tag);
            return;
        }
    }

    private void reject(Channel channel, long tag, String dlq, String reason, MessageEnvelope envelope)
            throws IOException {
        log.error("Error eventId={} motivo={}", envelope == null ? "invalido" : envelope.eventId(), reason);
        channel.basicNack(tag, false, false);
        log.warn("NACK requeue=false deliveryTag={} DLQ destino={}", tag, dlq);
    }
}
