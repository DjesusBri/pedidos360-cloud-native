package cl.duoc.pedidos360.productos.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import cl.duoc.pedidos360.productos.model.DescuentoPedido;

public interface DescuentoPedidoRepository extends JpaRepository<DescuentoPedido, Long> {
    Optional<DescuentoPedido> findByEventId(String eventId);
}
