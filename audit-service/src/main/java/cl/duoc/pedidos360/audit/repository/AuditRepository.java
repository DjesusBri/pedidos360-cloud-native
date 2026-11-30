package cl.duoc.pedidos360.audit.repository;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import cl.duoc.pedidos360.audit.model.AuditEvent;
public interface AuditRepository extends JpaRepository<AuditEvent, String> {
    List<AuditEvent> findAllByOrderByEventTimestampAscEventIdAsc();
    List<AuditEvent> findByPedidoIdOrderByEventTimestampAscEventIdAsc(Long pedidoId);
}
