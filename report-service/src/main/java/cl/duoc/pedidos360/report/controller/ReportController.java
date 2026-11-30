package cl.duoc.pedidos360.report.controller;
import java.util.List;
import org.springframework.web.bind.annotation.*;
import cl.duoc.pedidos360.report.service.ReportService;
import cl.duoc.pedidos360.report.dto.ReportDtos.*;
@RestController
@RequestMapping("/api/report")
public class ReportController {
    private final ReportService service;
    public ReportController(ReportService service) { this.service = service; }
    @GetMapping("/resumen") public Resumen resumen() { return service.resumen(); }
    @GetMapping("/ventas-por-hora") public List<VentaHora> horas() { return service.ventasPorHora(); }
    @GetMapping("/estados") public List<Estado> estados() { return service.estados(); }
    @GetMapping("/top-productos") public List<TopProducto> productos() { return service.topProductos(); }
    @GetMapping("/lead-time") public LeadTime leadTime() { return service.leadTime(); }
}
