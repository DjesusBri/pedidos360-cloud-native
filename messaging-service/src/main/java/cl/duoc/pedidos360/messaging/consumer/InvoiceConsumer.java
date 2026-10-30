package cl.duoc.pedidos360.messaging.consumer;

import java.io.IOException;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import cl.duoc.pedidos360.messaging.config.RabbitNames;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;

@Component
public class InvoiceConsumer {
    private final CommandHandler handler;
    public InvoiceConsumer(CommandHandler handler) { this.handler = handler; }
    @RabbitListener(queues = RabbitNames.INVOICE_QUEUE)
    public void receive(Message message, Channel channel) throws IOException {
        handler.handle(message, channel, MessageEnvelope.INVOICE, RabbitNames.INVOICE_DLQ);
    }
}
