package cl.duoc.pedidos360.messaging.consumer;

import java.io.IOException;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import cl.duoc.pedidos360.messaging.config.RabbitNames;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;

@Component
public class KitchenConsumer {
    private final CommandHandler handler;
    public KitchenConsumer(CommandHandler handler) { this.handler = handler; }
    @RabbitListener(queues = RabbitNames.KITCHEN_QUEUE)
    public void receive(Message message, Channel channel) throws IOException {
        handler.handle(message, channel, MessageEnvelope.KITCHEN, RabbitNames.KITCHEN_DLQ);
    }
}
