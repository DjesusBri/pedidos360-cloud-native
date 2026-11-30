package cl.duoc.pedidos360.bff.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.Set;
import cl.duoc.pedidos360.bff.service.AnalyticsClientService;

@RestController
@RequestMapping(value = "/api/bff", produces = "application/json")
@PreAuthorize("hasAuthority('SCOPE_pedidos.read') and hasRole('ADMIN')")
public class AnalyticsController {
    private final AnalyticsClientService service;
    private static final Set<String> METRICS = Set.of("resumen", "ventas-por-hora", "estados", "top-productos", "lead-time");
    public AnalyticsController(AnalyticsClientService service) { this.service = service; }
    @GetMapping("/audit") public String audit() { return service.audit(null); }
    @GetMapping("/audit/pedido/{pedidoId}")
    public String pedido(@PathVariable Long pedidoId) { return service.audit(pedidoId); }
    @GetMapping("/report/{metric}")
    public String report(@PathVariable String metric) {
        if (!METRICS.contains(metric)) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        return service.report(metric);
    }
}
