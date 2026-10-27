package cl.duoc.pedidos360.rabbitmqadmin.service;

import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.stereotype.Service;

@Service
public class RabbitAdminService {

    private final AmqpAdmin amqpAdmin;

    public RabbitAdminService(AmqpAdmin amqpAdmin) {
        this.amqpAdmin = amqpAdmin;
    }

    public void crearCola(String nombre, boolean durable) {
        Queue queue = new Queue(nombre, durable);
        amqpAdmin.declareQueue(queue);
    }

    public void eliminarCola(String nombre) {
        amqpAdmin.deleteQueue(nombre);
    }

    public void crearExchange(String nombre, boolean durable) {
        DirectExchange exchange =
                new DirectExchange(nombre, durable, false);

        amqpAdmin.declareExchange(exchange);
    }

    public void eliminarExchange(String nombre) {
        amqpAdmin.deleteExchange(nombre);
    }

    public void crearBinding(
            String cola,
            String exchange,
            String routingKey) {

        Queue queue = new Queue(cola, true);
        DirectExchange directExchange =
                new DirectExchange(exchange, true, false);

        Binding binding = BindingBuilder
                .bind(queue)
                .to(directExchange)
                .with(routingKey);

        amqpAdmin.declareBinding(binding);
    }

    public void eliminarBinding(
            String cola,
            String exchange,
            String routingKey) {

        Queue queue = new Queue(cola, true);
        DirectExchange directExchange =
                new DirectExchange(exchange, true, false);

        Binding binding = BindingBuilder
                .bind(queue)
                .to(directExchange)
                .with(routingKey);

        amqpAdmin.removeBinding(binding);
    }
}