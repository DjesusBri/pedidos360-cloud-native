
package cl.duoc.pedidos360.pedidos.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import cl.duoc.pedidos360.pedidos.config.RabbitMQNames;

@Service
public class PedidoEventPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(PedidoEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public PedidoEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publicarPedidoCreado(Long pedidoId) {

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQNames.PEDIDOS_EXCHANGE,
                    RabbitMQNames.PEDIDOS_ROUTING_KEY,
                    String.valueOf(pedidoId)
            );

            log.info(
                    "Publicacion solicitada para pedido creado: {}",
                    pedidoId
            );

        } catch (AmqpException ex) {

            log.error(
                    "No se pudo publicar el evento del pedido {}",
                    pedidoId,
                    ex
            );
        }
    }
}
