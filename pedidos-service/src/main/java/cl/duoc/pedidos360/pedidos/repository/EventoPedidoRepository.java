package cl.duoc.pedidos360.pedidos.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import cl.duoc.pedidos360.pedidos.model.EventoPedido;

public interface EventoPedidoRepository extends JpaRepository<EventoPedido, String> {
    List<EventoPedido> findTop50ByEnviadoFalseOrderByTimestampAsc();
}
