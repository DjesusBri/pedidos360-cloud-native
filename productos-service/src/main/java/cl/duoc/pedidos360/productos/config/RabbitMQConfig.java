package cl.duoc.pedidos360.productos.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public DirectExchange productosExchange() {
        return new DirectExchange(
                RabbitMQNames.PRODUCTOS_EXCHANGE,
                true,
                false
        );
    }

    @Bean
    public Queue productosQueue() {
        return QueueBuilder
                .durable(RabbitMQNames.PRODUCTOS_QUEUE)
                .withArgument(
                        "x-dead-letter-exchange",
                        RabbitMQNames.PRODUCTOS_DLX
                )
                .withArgument(
                        "x-dead-letter-routing-key",
                        RabbitMQNames.PRODUCTOS_DLQ_ROUTING_KEY
                )
                .build();
    }

    @Bean
    public Binding productosBinding(
            Queue productosQueue,
            DirectExchange productosExchange) {

        return BindingBuilder
                .bind(productosQueue)
                .to(productosExchange)
                .with(RabbitMQNames.PRODUCTOS_ROUTING_KEY);
    }

    @Bean
    public FanoutExchange productosDeadLetterExchange() {
        return new FanoutExchange(
                RabbitMQNames.PRODUCTOS_DLX,
                true,
                false
        );
    }

    @Bean
    public Queue productosDeadLetterQueue() {
        return QueueBuilder
                .durable(RabbitMQNames.PRODUCTOS_DLQ)
                .withArgument("x-message-ttl", 86400000)
                .build();
    }

    @Bean
    public Binding productosDeadLetterBinding(
            Queue productosDeadLetterQueue,
            FanoutExchange productosDeadLetterExchange) {

        return BindingBuilder
                .bind(productosDeadLetterQueue)
                .to(productosDeadLetterExchange);
    }
}