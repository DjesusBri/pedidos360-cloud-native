package cl.duoc.pedidos360.productos.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.duoc.pedidos360.productos.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @org.springframework.data.jpa.repository.Query("select e from Producto e where e.id = :id")
    java.util.Optional<Producto> findLockedById(@org.springframework.data.repository.query.Param("id") Long id);
}