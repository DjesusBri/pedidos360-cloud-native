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

@Service
public class PedidoService {

    private final PedidoRepository pedidoRepository;
    private final ProductoClientService productoClientService;

    public PedidoService(
            PedidoRepository pedidoRepository,
            ProductoClientService productoClientService) {

        this.pedidoRepository = pedidoRepository;
        this.productoClientService = productoClientService;
    }

    public List<Pedido> listarPedidos() {
        return pedidoRepository.findAll();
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

            /*
             * Validamos ahora para no permitir crear un pedido
             * evidentemente imposible.
             *
             * De todas formas, al ACEPTAR volveremos a revisar
             * el stock porque podría haber cambiado.
             */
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

        return pedidoRepository.save(pedido);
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

                /*
                 * Cuando un pedido pasa por primera vez
                 * de CREADO a ACEPTADO:
                 *
                 * 1. Validamos nuevamente todo el stock.
                 * 2. Si todo alcanza, descontamos.
                 */
                if (
                    "CREADO".equals(estadoActual)
                    &&
                    "ACEPTADO".equals(nuevoEstado)
                ) {

                    /*
                     * PRIMERA PASADA:
                     * comprobar todos los productos antes
                     * de descontar ninguno.
                     */
                    for (ItemPedido item :
                            pedido.getItems()) {

                        ProductoResponse producto =
                                productoClientService
                                        .obtenerProducto(
                                                item.getProductoId()
                                        );

                        if (
                            producto.getStock()
                            < item.getCantidad()
                        ) {

                            throw new ResponseStatusException(
                                    HttpStatus.BAD_REQUEST,
                                    "Stock insuficiente para "
                                            + producto.getNombre()
                            );
                        }
                    }

                    /*
                     * SEGUNDA PASADA:
                     * ahora sí descontamos.
                     */
                    for (ItemPedido item :
                            pedido.getItems()) {

                        productoClientService
                                .descontarStock(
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