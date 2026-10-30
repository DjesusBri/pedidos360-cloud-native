package cl.duoc.pedidos360.productos.controller;

import cl.duoc.pedidos360.productos.dto.DescontarPedidoRequest;
import cl.duoc.pedidos360.productos.service.StockPedidoService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/internal/stock/pedidos")
public class StockPedidoController {
    private final StockPedidoService service;
    public StockPedidoController(StockPedidoService service) { this.service = service; }
    @PostMapping
    public void descontar(@Valid @RequestBody DescontarPedidoRequest request) {
        try {
            service.descontar(request);
        } catch (org.springframework.dao.DataIntegrityViolationException concurrentDuplicate) {
            // Una transaccion concurrente pudo confirmar el mismo pedido.
            // Releer en otra transaccion verifica identidad antes de responder.
            service.descontar(request);
        }
    }
}
