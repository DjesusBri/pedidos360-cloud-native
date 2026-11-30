package cl.duoc.pedidos360.pedidos.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import cl.duoc.pedidos360.pedidos.model.EventoPedido;

public interface EventoPedidoRepository extends JpaRepository<EventoPedido, String> {
    List<EventoPedido> findTop50ByEnviadoFalseOrderByTimestampAsc();
    List<EventoPedido> findTop50ByPublicadoKafkaFalseOrderByTimestampAsc();

    @org.springframework.transaction.annotation.Transactional
    @org.springframework.data.jpa.repository.Modifying(clearAutomatically = true)
    @org.springframework.data.jpa.repository.Query("update EventoPedido e set e.publicadoKafka = true where e.eventId = :eventId")
    int marcarPublicadoKafka(@org.springframework.data.repository.query.Param("eventId") String eventId);
}
