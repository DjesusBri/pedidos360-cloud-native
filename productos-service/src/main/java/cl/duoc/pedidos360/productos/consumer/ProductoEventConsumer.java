package cl.duoc.pedidos360.productos.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import cl.duoc.pedidos360.productos.config.RabbitMQNames;
import cl.duoc.pedidos360.productos.service.ProductoService;

/**
 * Consumidor de eventos del dominio de productos.
 *
 * Escucha la cola que ya declara RabbitMQConfig (productos.queue), a la que
 * ProductoEventPublisher envia el id del producto actualizado.
 *
 * El consumidor solo recibe y valida el mensaje; la logica de negocio
 * esta en ProductoService.
 */
@Component
public class ProductoEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(ProductoEventConsumer.class);

    private final ProductoService productoService;

    public ProductoEventConsumer(ProductoService productoService) {
        this.productoService = productoService;
    }

    @RabbitListener(queues = RabbitMQNames.PRODUCTOS_QUEUE)
    public void onProductoActualizado(String mensaje) {

        log.info("Evento recibido en {}: {}",
                RabbitMQNames.PRODUCTOS_QUEUE, mensaje);

        Long productoId;

        try {
            productoId = Long.valueOf(mensaje.trim());
        } catch (NumberFormatException | NullPointerException ex) {
            // Mensaje mal formado: reintentar no sirve, va directo a la DLQ.
            throw new AmqpRejectAndDontRequeueException(
                    "Mensaje invalido, se esperaba un id de producto: " + mensaje,
                    ex
            );
        }

        productoService.procesarProductoActualizado(productoId);
    }
}