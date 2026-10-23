
package cl.duoc.pedidos360.pedidos.service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.pedidos360.pedidos.dto.CrearPedidoRequest;
import cl.duoc.pedidos360.pedidos.dto.ItemPedidoRequest;
import cl.duoc.pedidos360.pedidos.dto.ProductoResponse;
import cl.duoc.pedidos360.pedidos.model.ItemPedido;
import cl.duoc.pedidos360.pedidos.model.Pedido;
import cl.duoc.pedidos360.pedidos.repository.PedidoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoClientService productoClientService;
    private final PedidoEventPublisher pedidoEventPublisher;
    
    private static final Logger log =
        LoggerFactory.getLogger(PedidoService.class);

    public PedidoService(
            PedidoRepository pedidoRepository,
            ProductoClientService productoClientService,
            PedidoEventPublisher pedidoEventPublisher) {

        this.pedidoRepository = pedidoRepository;
        this.productoClientService = productoClientService;
        this.pedidoEventPublisher = pedidoEventPublisher;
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

        // Publicamos el evento utilizando su ID generado.
        pedidoEventPublisher.publicarPedidoCreado(
                pedidoGuardado.getId()
        );

        return pedidoGuardado;
    }

    /**
 * Procesa el evento "pedido creado" recibido por RabbitMQ.
 *
 * @Transactional es necesario: el consumidor corre fuera de una peticion web,
 * y sin transaccion pedido.getItems() (carga perezosa) lanzaria
 * LazyInitializationException.
 */
@Transactional(readOnly = true)
public void procesarPedidoCreado(Long pedidoId) {

    Pedido pedido = pedidoRepository.findById(pedidoId)
            .orElseThrow(() -> new IllegalStateException(
                    "El pedido " + pedidoId + " no existe"));

    // Idempotencia: si el mensaje llega repetido y el pedido ya avanzo, se ignora.
    if (!"CREADO".equals(pedido.getEstado())) {
        log.info("Pedido {} ignorado, estado actual: {}",
                pedidoId, pedido.getEstado());
        return;
    }

    for (ItemPedido item : pedido.getItems()) {

        ProductoResponse producto =
                productoClientService.obtenerProducto(item.getProductoId());

        if (producto == null
                || producto.getStock() < item.getCantidad()) {

            log.warn("Pedido {}: stock insuficiente o producto {} inexistente",
                    pedidoId, item.getProductoId());
        }
    }

    log.info("Pedido {} procesado correctamente ({} items, total {})",
            pedidoId, pedido.getItems().size(), pedido.getTotal());
}
    public Optional<Pedido> actualizarPedido(
            Long id,
            Pedido pedidoActualizado) {

        return pedidoRepository.findById(id)
                .map(pedido -> {

                    String estadoActual =
                            pedido.getEstado();

                    String nuevoEstado =
                            pedidoActualizado.getEstado();

                    if (
                            "CREADO".equals(estadoActual)
                            &&
                            "ACEPTADO".equals(nuevoEstado)
                    ) {

                        for (ItemPedido item : pedido.getItems()) {

                            ProductoResponse producto =
                                    productoClientService.obtenerProducto(
                                            item.getProductoId()
                                    );

                            if (producto.getStock() < item.getCantidad()) {

                                throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Stock insuficiente para "
                                                + producto.getNombre()
                                );
                            }
                        }

                        for (ItemPedido item : pedido.getItems()) {

                            productoClientService.descontarStock(
                                    item.getProductoId(),
                                    item.getCantidad()
                            );
                        }
                    }

                    pedido.setEstado(nuevoEstado);

                    return pedidoRepository.save(pedido);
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


