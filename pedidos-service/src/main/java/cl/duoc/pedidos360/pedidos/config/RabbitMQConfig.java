package cl.duoc.pedidos360.pedidos.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.core.FanoutExchange;

@Configuration
public class RabbitMQConfig {

    @Bean
    public DirectExchange pedidosExchange() {
        return new DirectExchange(
                RabbitMQNames.PEDIDOS_EXCHANGE,
                true,
                false
        );
    }

    @Bean
    public Queue pedidosQueue() {
        return QueueBuilder
                .durable(RabbitMQNames.PEDIDOS_QUEUE)
                .withArgument(
                        "x-dead-letter-exchange",
                        RabbitMQNames.PEDIDOS_DLX
                )
                .withArgument(
                        "x-dead-letter-routing-key",
                        RabbitMQNames.PEDIDOS_DLQ_ROUTING_KEY
                )
                .build();
    }

    @Bean
    public Binding pedidosBinding(
            Queue pedidosQueue,
            DirectExchange pedidosExchange) {

        return BindingBuilder
                .bind(pedidosQueue)
                .to(pedidosExchange)
                .with(RabbitMQNames.PEDIDOS_ROUTING_KEY);
    }

    @Bean
    public FanoutExchange pedidosDeadLetterExchange() {
        return new FanoutExchange(
                RabbitMQNames.PEDIDOS_DLX,
                true,
                false
        );
    }

    @Bean
    public Queue pedidosDeadLetterQueue() {
        return QueueBuilder
                .durable(RabbitMQNames.PEDIDOS_DLQ)
                .withArgument("x-message-ttl", 86400000)
                .build();
    }

    @Bean
    public Binding pedidosDeadLetterBinding(
            Queue pedidosDeadLetterQueue,
            FanoutExchange pedidosDeadLetterExchange) {

        return BindingBuilder
                .bind(pedidosDeadLetterQueue)
                .to(pedidosDeadLetterExchange);
    }
}