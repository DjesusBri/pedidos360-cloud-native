package cl.duoc.pedidos360.messaging.service;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;
import static cl.duoc.pedidos360.messaging.config.RabbitNames.*;

@Service
public class CommandPublisher {
    private static final Logger log = LoggerFactory.getLogger(CommandPublisher.class);
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper;

    public CommandPublisher(RabbitTemplate rabbit, ObjectMapper mapper) {
        this.rabbit = rabbit;
        this.mapper = mapper;
    }

    public void publishOrder(MessageEnvelope event) {
        publish(event.command(MessageEnvelope.EMAIL), EMAIL_KEY);
        if ("ACEPTADO".equals(event.payload().estadoNuevo())) {
            publish(event.command(MessageEnvelope.KITCHEN), KITCHEN_KEY);
        }
        if ("ENTREGADO".equals(event.payload().estadoNuevo())) {
            publish(event.command(MessageEnvelope.INVOICE), INVOICE_KEY);
        }
    }

    public void publish(MessageEnvelope command, String key) {
        var properties = new MessageProperties();
        properties.setContentType(MessageProperties.CONTENT_TYPE_JSON);
        properties.setContentEncoding(StandardCharsets.UTF_8.name());
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
        properties.setMessageId(command.eventId().toString());
        properties.setCorrelationId(command.correlationId().toString());
        var correlation = new CorrelationData(command.eventId() + ":" + command.type());
        try {
            rabbit.send(DIRECT, key, new Message(mapper.writeValueAsBytes(command), properties), correlation);
            var confirm = correlation.getFuture().get(5, TimeUnit.SECONDS);
            if (!confirm.ack() || correlation.getReturned() != null) {
                throw new AmqpException("Publicacion no confirmada o sin ruta");
            }
            log.info("Publicado type={} eventId={} traceId={} routingKey={}",
                    command.type(), command.eventId(), command.traceId(), key);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AmqpException("Publicacion interrumpida", ex);
        } catch (Exception ex) {
            throw new AmqpException("No se pudo confirmar publicacion " + command.eventId(), ex);
        }
    }
}
