package cl.duoc.pedidos360.bff.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.pedidos360.bff.service.PedidoClientService;
import cl.duoc.pedidos360.bff.service.ProductoClientService;

@RestController
@RequestMapping("/api/bff")
public class BffController {

    private final ProductoClientService productoClientService;
    private final PedidoClientService pedidoClientService;

    public BffController(
            ProductoClientService productoClientService,
            PedidoClientService pedidoClientService) {

        this.productoClientService = productoClientService;
        this.pedidoClientService = pedidoClientService;
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.read')")
    @GetMapping("/productos")
    public String obtenerProductos() {
        return productoClientService.listarProductos();
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.read')")
    @GetMapping("/pedidos")
    public String obtenerPedidos() {
        return pedidoClientService.listarPedidos();
    }
}