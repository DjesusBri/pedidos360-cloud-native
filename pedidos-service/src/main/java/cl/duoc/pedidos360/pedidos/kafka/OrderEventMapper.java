package cl.duoc.pedidos360.pedidos.kafka;

import cl.duoc.pedidos360.pedidos.kafka.dto.*;
import cl.duoc.pedidos360.pedidos.model.*;

public final class OrderEventMapper {
    private OrderEventMapper() {}
    public static String eventType(String state) {
        return switch (EstadoPedido.parse(state)) {
            case CREADO -> "OrderCreated";
            case ACEPTADO -> "OrderAccepted";
            case EN_PREPARACION -> "OrderPreparing";
            case DESPACHADO -> "OrderDispatched";
            case ENTREGADO -> "OrderDelivered";
            case CANCELADO -> "OrderCancelled";
        };
    }
    public static OrderEvent from(EventoPedido event, Pedido pedido) {
        var items = pedido.getItems().stream().map(item -> new OrderItemEvent(
                item.getProductoId(), item.getNombreProducto(), item.getCantidad(),
                item.getPrecioUnitario(), item.getSubtotal())).toList();
        return new OrderEvent(eventType(event.getEstadoNuevo()), event.getEventId(), event.getTimestamp(),
                event.getEventId(), event.getEventId(), new OrderEventPayload(event.getPedidoId(),
                event.getUsuario(), event.getEstadoAnterior(), EstadoPedido.parse(event.getEstadoNuevo()).name(),
                pedido.getTotal(), items));
    }
}
