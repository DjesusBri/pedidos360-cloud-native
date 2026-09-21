package cl.duoc.pedidos360.bff.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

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

    @PreAuthorize("hasAuthority('SCOPE_pedidos.write')")
    @PostMapping("/productos")
    public ResponseEntity<String> crearProducto(
            @RequestBody Map<String, Object> producto) {

        return productoClientService.crearProducto(producto);
    }
    @PreAuthorize("hasAuthority('SCOPE_pedidos.write')")
    @PutMapping("/productos/{id}")
    public ResponseEntity<String> actualizarProducto(
            @PathVariable Long id,
            @RequestBody Map<String, Object> producto) {

        return productoClientService.actualizarProducto(id, producto);
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.write')")
    @DeleteMapping("/productos/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @PathVariable Long id) {

        return productoClientService.eliminarProducto(id);
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.read')")
    @GetMapping("/pedidos")
    public String obtenerPedidos() {
        return pedidoClientService.listarPedidos();
    }
        @PreAuthorize("hasAuthority('SCOPE_pedidos.read')")
    @GetMapping("/pedidos/{id}")
    public ResponseEntity<String> obtenerPedido(
            @PathVariable Long id) {

        return pedidoClientService.obtenerPedido(id);
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.write')")
    @PostMapping("/pedidos")
    public ResponseEntity<String> crearPedido(
            @RequestBody Map<String, Object> pedido) {

        return pedidoClientService.crearPedido(pedido);
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.write')")
    @PutMapping("/pedidos/{id}")
    public ResponseEntity<String> actualizarPedido(
            @PathVariable Long id,
            @RequestBody Map<String, Object> pedido) {

        return pedidoClientService.actualizarPedido(id, pedido);
    }
}