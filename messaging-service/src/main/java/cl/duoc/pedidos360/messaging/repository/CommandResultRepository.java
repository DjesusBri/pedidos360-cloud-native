package cl.duoc.pedidos360.messaging.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import cl.duoc.pedidos360.messaging.model.CommandResult;

public interface CommandResultRepository extends JpaRepository<CommandResult, String> {
    List<CommandResult> findTop100ByTypeAndUsuarioOrderByProcessedAtDesc(String type, String usuario);
}
