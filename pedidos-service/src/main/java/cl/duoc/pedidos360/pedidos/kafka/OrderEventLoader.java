package cl.duoc.pedidos360.pedidos.kafka;

import cl.duoc.pedidos360.pedidos.kafka.dto.OrderEvent;
import cl.duoc.pedidos360.pedidos.model.EventoPedido;
import cl.duoc.pedidos360.pedidos.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderEventLoader {
    private final PedidoRepository pedidos;
    public OrderEventLoader(PedidoRepository pedidos) { this.pedidos = pedidos; }

    @Transactional(readOnly = true)
    public OrderEvent load(EventoPedido event) {
        var pedido = pedidos.findById(event.getPedidoId()).orElseThrow(() ->
                new IllegalStateException("Pedido no disponible para evento " + event.getEventId()));
        return OrderEventMapper.from(event, pedido); // materializa items dentro de la transaccion
    }
}
