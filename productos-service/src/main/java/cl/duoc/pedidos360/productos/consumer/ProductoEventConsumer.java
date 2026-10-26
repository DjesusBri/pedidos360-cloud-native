package cl.duoc.pedidos360.productos.consumer;

import com.rabbitmq.client.Channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import cl.duoc.pedidos360.productos.config.RabbitMQNames;
import cl.duoc.pedidos360.productos.service.ProductoService;

@Component
public class ProductoEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(ProductoEventConsumer.class);

    private static final int MAX_INTENTOS = 3;
    private static final long ESPERA_REINTENTO_MS = 2000;

    private final ProductoService productoService;

    public ProductoEventConsumer(ProductoService productoService) {
        this.productoService = productoService;
    }

    @RabbitListener(queues = RabbitMQNames.PRODUCTOS_QUEUE)
    public void onProductoActualizado(
            String mensaje,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws Exception {

        log.info(
                "Evento recibido en {}: {}",
                RabbitMQNames.PRODUCTOS_QUEUE,
                mensaje
        );

        Long productoId;

        try {
            productoId = Long.valueOf(mensaje.trim());

        } catch (NumberFormatException | NullPointerException ex) {

            log.error(
                    "Mensaje rechazado en {}. Se esperaba un id de producto valido: {}",
                    RabbitMQNames.PRODUCTOS_QUEUE,
                    mensaje,
                    ex
            );

            channel.basicNack(deliveryTag, false, false);

            log.warn(
                    "NACK enviado. El mensaje sera enviado a la DLQ: {}",
                    RabbitMQNames.PRODUCTOS_DLQ
            );

            return;
        }

        for (int intento = 1; intento <= MAX_INTENTOS; intento++) {

            try {

                log.info(
                        "Procesando producto {}. Intento {}/{}",
                        productoId,
                        intento,
                        MAX_INTENTOS
                );

                productoService.procesarProductoActualizado(productoId);

                channel.basicAck(deliveryTag, false);

                log.info(
                        "ACK enviado para producto {}. Mensaje procesado correctamente.",
                        productoId
                );

                return;

            } catch (RuntimeException ex) {

                log.warn(
                        "Error recuperable procesando producto {}. Intento {}/{} fallido: {}",
                        productoId,
                        intento,
                        MAX_INTENTOS,
                        ex.getMessage()
                );

                if (intento == MAX_INTENTOS) {

                    channel.basicNack(deliveryTag, false, false);

                    log.error(
                            "Reintentos agotados para producto {}. NACK definitivo enviado a {}",
                            productoId,
                            RabbitMQNames.PRODUCTOS_DLQ
                    );

                    return;
                }

                try {
                    Thread.sleep(ESPERA_REINTENTO_MS);

                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();

                    channel.basicNack(deliveryTag, false, false);

                    log.error(
                            "Reintento interrumpido para producto {}. Mensaje enviado a {}",
                            productoId,
                            RabbitMQNames.PRODUCTOS_DLQ
                    );

                    return;
                }
            }
        }
    }
}