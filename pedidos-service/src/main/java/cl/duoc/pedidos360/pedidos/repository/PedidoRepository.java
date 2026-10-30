package cl.duoc.pedidos360.pedidos.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.pedidos360.pedidos.model.Pedido;

public interface PedidoRepository
        extends JpaRepository<Pedido, Long> {

    List<Pedido> findByUsuario(String usuario);

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Pedido e where e.id = :id")
    java.util.Optional<Pedido> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);
}