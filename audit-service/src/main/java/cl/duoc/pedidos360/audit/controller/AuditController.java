package cl.duoc.pedidos360.audit.controller;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import cl.duoc.pedidos360.audit.dto.AuditTimelineEvent;
import cl.duoc.pedidos360.audit.service.AuditService;

@RestController
@RequestMapping("/api/audit")
public class AuditController {
    private final AuditService service;
    public AuditController(AuditService service) { this.service = service; }
    @GetMapping public List<AuditTimelineEvent> all() { return service.timeline(null); }
    @GetMapping("/pedido/{pedidoId}")
    public List<AuditTimelineEvent> pedido(@PathVariable Long pedidoId) { return service.timeline(pedidoId); }
    @GetMapping("/evento/{eventId}")
    public AuditTimelineEvent event(@PathVariable String eventId) { return service.event(eventId); }
}
