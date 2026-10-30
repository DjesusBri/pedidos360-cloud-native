package cl.duoc.pedidos360.messaging.controller;

import java.util.List;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;
import cl.duoc.pedidos360.messaging.model.CommandResult;
import cl.duoc.pedidos360.messaging.repository.CommandResultRepository;
import cl.duoc.pedidos360.messaging.service.CommandPublisher;

@RestController
@RequestMapping("/internal")
public class MessagingController {
    private final CommandPublisher publisher;
    private final CommandResultRepository results;
    public MessagingController(CommandPublisher publisher, CommandResultRepository results) {
        this.publisher = publisher;
        this.results = results;
    }
    @PostMapping("/order-events")
    public ResponseEntity<Void> orderEvent(@Valid @RequestBody MessageEnvelope event) {
        if (!MessageEnvelope.ORDER_CHANGED.equals(event.type())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tipo de evento invalido");
        }
        publisher.publishOrder(event);
        return ResponseEntity.accepted().build();
    }
    @GetMapping("/notifications")
    public List<CommandResult> notifications(@RequestParam String usuario) {
        return results.findTop100ByTypeAndUsuarioOrderByProcessedAtDesc(MessageEnvelope.EMAIL, usuario);
    }
    @GetMapping("/health")
    public String health() { return "UP"; }
}
