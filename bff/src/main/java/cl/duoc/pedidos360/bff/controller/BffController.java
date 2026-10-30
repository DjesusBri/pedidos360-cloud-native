
package cl.duoc.pedidos360.bff.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.pedidos360.bff.service.PedidoClientService;
import cl.duoc.pedidos360.bff.service.ProductoClientService;

@RestController
@RequestMapping("/api/bff")
public class BffController {

    private final ProductoClientService productoClientService;
    private final PedidoClientService pedidoClientService;
    private final cl.duoc.pedidos360.bff.service.NotificationClientService notificationClientService;

    public BffController(
            ProductoClientService productoClientService,
            PedidoClientService pedidoClientService,
            cl.duoc.pedidos360.bff.service.NotificationClientService notificationClientService) {

        this.productoClientService = productoClientService;
        this.pedidoClientService = pedidoClientService;
        this.notificationClientService = notificationClientService;
    }

    // CONSULTAR PRODUCTOS
    // ADMIN, OPERADOR, CLIENTE y AUDITOR

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.read') " +
        "and hasAnyRole('ADMIN', 'OPERADOR', 'CLIENTE', 'AUDITOR')"
    )
    @GetMapping("/productos")
    public String obtenerProductos() {

        return productoClientService.listarProductos();
    }

    // CREAR PRODUCTO
    // Solo ADMIN

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.write') " +
        "and hasRole('ADMIN')"
    )
    @PostMapping("/productos")
    public ResponseEntity<String> crearProducto(
            @RequestBody Map<String, Object> producto) {

        return productoClientService.crearProducto(producto);
    }

    // ACTUALIZAR PRODUCTO
    // Solo ADMIN

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.write') " +
        "and hasRole('ADMIN')"
    )
    @PutMapping("/productos/{id}")
    public ResponseEntity<String> actualizarProducto(
            @PathVariable Long id,
            @RequestBody Map<String, Object> producto) {

        return productoClientService
                .actualizarProducto(id, producto);
    }

    // ELIMINAR PRODUCTO
    // Solo ADMIN

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.write') " +
        "and hasRole('ADMIN')"
    )
    @DeleteMapping("/productos/{id}")
    public ResponseEntity<Void> eliminarProducto(
            @PathVariable Long id) {

        return productoClientService.eliminarProducto(id);
    }

    // CONSULTAR TODOS LOS PEDIDOS
    // ADMIN, OPERADOR y AUDITOR

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.read') " +
        "and hasAnyRole('ADMIN', 'OPERADOR', 'AUDITOR')"
    )
    @GetMapping("/pedidos")
    public String obtenerPedidos() {

        return pedidoClientService.listarPedidos();
    }

    // CONSULTAR PEDIDOS PROPIOS
    // Solo CLIENTE

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.read') " +
        "and hasRole('CLIENTE')"
    )
    @GetMapping("/pedidos/mios")
    public String obtenerMisPedidos(
            @AuthenticationPrincipal Jwt jwt) {

        String usuario = obtenerUsuarioDesdeJwt(jwt);

        return pedidoClientService
                .listarPedidosPorUsuario(usuario);
    }

    // CONSULTAR DETALLE DE UN PEDIDO
    // ADMIN, OPERADOR y AUDITOR

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.read') " +
        "and hasAnyRole('ADMIN', 'OPERADOR', 'AUDITOR')"
    )
    @GetMapping("/pedidos/{id}")
    public ResponseEntity<String> obtenerPedido(
            @PathVariable Long id) {

        return pedidoClientService.obtenerPedido(id);
    }

    // CREAR PEDIDO
    // ADMIN, OPERADOR y CLIENTE

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.write') " +
        "and hasAnyRole('ADMIN', 'OPERADOR', 'CLIENTE')"
    )
    @PostMapping("/pedidos")
    public ResponseEntity<String> crearPedido(
            @AuthenticationPrincipal Jwt jwt,
            @RequestBody Map<String, Object> pedido) {

        String usuario = obtenerUsuarioDesdeJwt(jwt);

        pedido.put("usuario", usuario);

        return pedidoClientService.crearPedido(pedido);
    }

    // ACTUALIZAR PEDIDO
    // ADMIN y OPERADOR

    @PreAuthorize(
        "hasAuthority('SCOPE_pedidos.write') " +
        "and hasAnyRole('ADMIN', 'OPERADOR')"
    )
    @PutMapping("/pedidos/{id}")
    public ResponseEntity<String> actualizarPedido(
            @PathVariable Long id,
            @RequestBody Map<String, Object> pedido) {

        return pedidoClientService
                .actualizarPedido(id, pedido);
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.write') and hasAnyRole('ADMIN', 'OPERADOR')")
    @PutMapping("/pedidos/{id}/estado")
    public ResponseEntity<String> cambiarEstado(@PathVariable Long id, @RequestBody Map<String, Object> request) {
        return pedidoClientService.cambiarEstado(id, request);
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.read') and hasAnyRole('ADMIN', 'OPERADOR', 'CLIENTE', 'AUDITOR')")
    @GetMapping("/notificaciones")
    public String notificaciones(@AuthenticationPrincipal Jwt jwt) {
        // Nunca acepta el usuario desde el navegador.
        return notificationClientService.notifications(obtenerUsuarioDesdeJwt(jwt));
    }

    // OBTENER USUARIO AUTENTICADO

    private String obtenerUsuarioDesdeJwt(Jwt jwt) {

        String usuario;

        usuario = jwt.getClaimAsString("preferred_username");

        if (usuario != null && !usuario.isBlank()) {
            return usuario;
        }

        usuario = jwt.getClaimAsString("upn");

        if (usuario != null && !usuario.isBlank()) {
            return usuario;
        }

        usuario = jwt.getClaimAsString("email");

        if (usuario != null && !usuario.isBlank()) {
            return usuario;
        }

        usuario = jwt.getClaimAsString("unique_name");

        if (usuario != null && !usuario.isBlank()) {
            return usuario;
        }

        return jwt.getSubject();
    }
}
