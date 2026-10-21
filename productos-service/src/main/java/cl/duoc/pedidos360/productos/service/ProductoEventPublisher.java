
package cl.duoc.pedidos360.productos.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import cl.duoc.pedidos360.productos.config.RabbitMQNames;

@Service
public class ProductoEventPublisher {

    private static final Logger log =
            LoggerFactory.getLogger(ProductoEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public ProductoEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publicarProductoActualizado(Long productoId) {

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQNames.PRODUCTOS_EXCHANGE,
                    RabbitMQNames.PRODUCTOS_ROUTING_KEY,
                    String.valueOf(productoId)
            );

            log.info(
                    "Publicacion solicitada para producto actualizado: {}",
                    productoId
            );

        } catch (AmqpException ex) {

            log.error(
                    "No se pudo publicar el evento del producto {}",
                    productoId,
                    ex
            );
        }
    }
}
