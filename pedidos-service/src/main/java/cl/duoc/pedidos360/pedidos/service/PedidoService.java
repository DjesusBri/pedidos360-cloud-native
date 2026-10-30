
package cl.duoc.pedidos360.pedidos.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import cl.duoc.pedidos360.pedidos.model.EstadoPedido;
import cl.duoc.pedidos360.pedidos.model.EventoPedido;
import cl.duoc.pedidos360.pedidos.repository.EventoPedidoRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.pedidos360.pedidos.dto.CrearPedidoRequest;
import cl.duoc.pedidos360.pedidos.dto.ItemPedidoRequest;
import cl.duoc.pedidos360.pedidos.dto.ProductoResponse;
import cl.duoc.pedidos360.pedidos.model.ItemPedido;
import cl.duoc.pedidos360.pedidos.model.Pedido;
import cl.duoc.pedidos360.pedidos.repository.PedidoRepository;

import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    private final PedidoRepository pedidoRepository;
    private final ProductoClientService productoClientService;
    private final EventoPedidoRepository eventos;
    

    public PedidoService(
            PedidoRepository pedidoRepository,
            ProductoClientService productoClientService,
            EventoPedidoRepository eventos) {

        this.pedidoRepository = pedidoRepository;
        this.productoClientService = productoClientService;
        this.eventos = eventos;
    }

    public List<Pedido> listarPedidos() {
        return pedidoRepository.findAll();
    }

    public List<Pedido> listarPedidosPorUsuario(String usuario) {
        return pedidoRepository.findByUsuario(usuario);
    }

    public Optional<Pedido> obtenerPedidoPorId(Long id) {
        return pedidoRepository.findById(id);
    }

    @Transactional
    public Pedido crearPedido(CrearPedidoRequest request) {

        Pedido pedido = new Pedido();

        pedido.setFecha(LocalDateTime.now());
        pedido.setEstado("CREADO");
        pedido.setUsuario(request.getUsuario());

        BigDecimal total = BigDecimal.ZERO;

        for (ItemPedidoRequest itemRequest : request.getItems()) {

            ProductoResponse producto =
                    productoClientService.obtenerProducto(
                            itemRequest.getProductoId()
                    );

            if (producto == null) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Producto no encontrado"
                );
            }

            if (itemRequest.getCantidad() <= 0) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La cantidad debe ser mayor a 0"
                );
            }

            if (producto.getStock() < itemRequest.getCantidad()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Stock insuficiente para " + producto.getNombre()
                );
            }

            BigDecimal subtotal =
                    producto.getPrecio().multiply(
                            BigDecimal.valueOf(
                                    itemRequest.getCantidad()
                            )
                    );

            ItemPedido item = new ItemPedido();

            item.setProductoId(producto.getId());
            item.setNombreProducto(producto.getNombre());
            item.setCantidad(itemRequest.getCantidad());
            item.setPrecioUnitario(producto.getPrecio());
            item.setSubtotal(subtotal);

            pedido.agregarItem(item);

            total = total.add(subtotal);
        }

        pedido.setTotal(total);

        // Guardamos primero el pedido en la base de datos.
        Pedido pedidoGuardado = pedidoRepository.save(pedido);

        entityManager.persist(new EventoPedido(UUID.randomUUID(), pedidoGuardado, "NUEVO"));

        return pedidoGuardado;
    }

    @Transactional
    public Optional<Pedido> actualizarPedido(Long id, Pedido pedidoActualizado) {
        var destino = EstadoPedido.parse(pedidoActualizado.getEstado());
        UUID eventId = UUID.nameUUIDFromBytes((id + ":" + destino).getBytes(StandardCharsets.UTF_8));
        return cambiarEstado(id, destino.name(), eventId);
    }

    @Transactional
    public Optional<Pedido> cambiarEstado(Long id, String estado, UUID eventId) {
        var destino = EstadoPedido.parse(estado);
        return pedidoRepository.findLockedById(id).map(pedido -> {
            var repetido = eventos.findById(eventId.toString());
            if (repetido.isPresent()) {
                if (!repetido.get().getPedidoId().equals(id)
                        || !repetido.get().getEstadoNuevo().equals(destino.name())) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "eventId reutilizado con otros datos");
                }
                return pedido;
            }
            var anterior = EstadoPedido.parse(pedido.getEstado());
            anterior.validarTransicion(destino);
            if (anterior == destino) return pedido;
            if (destino == EstadoPedido.ACEPTADO) {
                // La identidad estable del descuento permite recuperar un timeout HTTP
                // sin repetir efectos aunque el cliente envie un nuevo eventId.
                UUID descuentoId = UUID.nameUUIDFromBytes(
                        ("aceptar:" + id).getBytes(StandardCharsets.UTF_8));
                productoClientService.descontarPedido(pedido, descuentoId);
            }
            pedido.setEstado(destino.name());
            pedidoRepository.save(pedido);
            entityManager.persist(new EventoPedido(eventId, pedido, anterior.name()));
            return pedido;
        });
    }

    public boolean eliminarPedido(Long id) {

        if (!pedidoRepository.existsById(id)) {
            return false;
        }

        pedidoRepository.deleteById(id);

        return true;
    }
}


