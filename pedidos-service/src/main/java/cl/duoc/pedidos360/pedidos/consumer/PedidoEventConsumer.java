package cl.duoc.pedidos360.pedidos.consumer;

import com.rabbitmq.client.Channel;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.pedidos360.pedidos.config.RabbitMQNames;
import cl.duoc.pedidos360.pedidos.service.PedidoService;

@Component
public class PedidoEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(PedidoEventConsumer.class);

    private static final int MAX_INTENTOS = 3;
    private static final long ESPERA_REINTENTO_MS = 2000;

    private final PedidoService pedidoService;

    public PedidoEventConsumer(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @RabbitListener(queues = RabbitMQNames.PEDIDOS_QUEUE)
    public void onPedidoCreado(
            String mensaje,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws Exception {

        log.info(
                "Evento recibido en {}: {}",
                RabbitMQNames.PEDIDOS_QUEUE,
                mensaje
        );

        Long pedidoId;

        try {
            pedidoId = Long.valueOf(mensaje.trim());

        } catch (NumberFormatException | NullPointerException ex) {

            log.error(
                    "Mensaje rechazado en {}. Se esperaba un id de pedido valido: {}",
                    RabbitMQNames.PEDIDOS_QUEUE,
                    mensaje,
                    ex
            );

            channel.basicNack(deliveryTag, false, false);

            log.warn(
                    "NACK enviado. El mensaje sera enviado a la DLQ: {}",
                    RabbitMQNames.PEDIDOS_DLQ
            );

            return;
        }

        for (int intento = 1; intento <= MAX_INTENTOS; intento++) {

            try {

                log.info(
                        "Procesando pedido {}. Intento {}/{}",
                        pedidoId,
                        intento,
                        MAX_INTENTOS
                );

                pedidoService.procesarPedidoCreado(pedidoId);

                channel.basicAck(deliveryTag, false);

                log.info(
                        "ACK enviado para pedido {}. Mensaje procesado correctamente.",
                        pedidoId
                );

                return;

            } catch (IllegalStateException | ResponseStatusException ex) {

                log.error(
                        "Error no recuperable procesando pedido {}: {}",
                        pedidoId,
                        ex.getMessage()
                );

                channel.basicNack(deliveryTag, false, false);

                log.warn(
                        "NACK definitivo para pedido {}. El mensaje sera enviado a {}",
                        pedidoId,
                        RabbitMQNames.PEDIDOS_DLQ
                );

                return;

            } catch (RuntimeException ex) {

                log.warn(
                        "Error recuperable procesando pedido {}. Intento {}/{} fallido: {}",
                        pedidoId,
                        intento,
                        MAX_INTENTOS,
                        ex.getMessage()
                );

                if (intento == MAX_INTENTOS) {

                    channel.basicNack(deliveryTag, false, false);

                    log.error(
                            "Reintentos agotados para pedido {}. NACK definitivo enviado a {}",
                            pedidoId,
                            RabbitMQNames.PEDIDOS_DLQ
                    );

                    return;
                }

                try {
                    Thread.sleep(ESPERA_REINTENTO_MS);

                } catch (InterruptedException interruptedException) {
                    Thread.currentThread().interrupt();

                    channel.basicNack(deliveryTag, false, false);

                    log.error(
                            "Reintento interrumpido para pedido {}. Mensaje enviado a {}",
                            pedidoId,
                            RabbitMQNames.PEDIDOS_DLQ
                    );

                    return;
                }
            }
        }
    }
}