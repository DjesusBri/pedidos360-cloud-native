package cl.duoc.pedidos360.pedidos.consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import cl.duoc.pedidos360.pedidos.config.RabbitMQNames;
import cl.duoc.pedidos360.pedidos.service.PedidoService;

/**
 * Consumidor de eventos del dominio de pedidos.
 *
 * Escucha la cola que ya declara RabbitMQConfig (pedidos.queue), a la que
 * PedidoEventPublisher envia el id del pedido creado como texto.
 *
 * El consumidor solo recibe y valida el mensaje; la logica de negocio
 * esta en PedidoService.
 */
@Component
public class PedidoEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(PedidoEventConsumer.class);

    private final PedidoService pedidoService;

    public PedidoEventConsumer(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @RabbitListener(queues = RabbitMQNames.PEDIDOS_QUEUE)
    public void onPedidoCreado(String mensaje) {

        log.info("Evento recibido en {}: {}",
                RabbitMQNames.PEDIDOS_QUEUE, mensaje);

        Long pedidoId;

        try {
            pedidoId = Long.valueOf(mensaje.trim());
        } catch (NumberFormatException | NullPointerException ex) {
            // Mensaje mal formado: reintentar no sirve, va directo a la DLQ.
            throw new AmqpRejectAndDontRequeueException(
                    "Mensaje invalido, se esperaba un id de pedido: " + mensaje,
                    ex
            );
        }

        pedidoService.procesarPedidoCreado(pedidoId);
    }
}