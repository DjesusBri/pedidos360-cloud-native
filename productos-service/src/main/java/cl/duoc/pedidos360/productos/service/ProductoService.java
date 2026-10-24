
package cl.duoc.pedidos360.productos.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.pedidos360.productos.model.Producto;
import cl.duoc.pedidos360.productos.repository.ProductoRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final ProductoEventPublisher productoEventPublisher;

    private static final Logger log =
        LoggerFactory.getLogger(ProductoService.class);

// Stock a partir del cual se considera "bajo". Ajustalo a tu criterio.
private static final int UMBRAL_STOCK_BAJO = 5;

    public ProductoService(
            ProductoRepository productoRepository,
            ProductoEventPublisher productoEventPublisher) {

        this.productoRepository = productoRepository;
        this.productoEventPublisher = productoEventPublisher;
    }

    public List<Producto> listarProductos() {
        return productoRepository.findAll();
    }

    public Optional<Producto> obtenerProductoPorId(Long id) {
        return productoRepository.findById(id);
    }

    public Producto crearProducto(Producto producto) {
        return productoRepository.save(producto);
    }

    public Optional<Producto> actualizarProducto(
            Long id,
            Producto productoActualizado) {

        return productoRepository.findById(id)
                .map(producto -> {

                    producto.setNombre(
                            productoActualizado.getNombre()
                    );

                    producto.setDescripcion(
                            productoActualizado.getDescripcion()
                    );

                    producto.setPrecio(
                            productoActualizado.getPrecio()
                    );

                    producto.setStock(
                            productoActualizado.getStock()
                    );

                    Producto productoGuardado =
                            productoRepository.save(producto);

                    // Publicar evento de producto actualizado.
                    productoEventPublisher.publicarProductoActualizado(
                            productoGuardado.getId()
                    );

                    return productoGuardado;
                });
    }
    /**
 * Procesa el evento "producto actualizado" recibido por RabbitMQ.
 * Si el producto ya no existe (fue eliminado) o el stock quedo bajo,
 * lo deja registrado en el log.
 */
public void procesarProductoActualizado(Long productoId) {

    Optional<Producto> encontrado =
            productoRepository.findById(productoId);

    if (encontrado.isEmpty()) {
        // Pudo eliminarse despues de publicarse el evento: no es un error.
        log.warn("Producto {} ya no existe, evento ignorado", productoId);
        return;
    }

    Producto producto = encontrado.get();

    if (producto.getStock() <= 0) {
        log.warn("Producto {} ({}) AGOTADO",
                productoId, producto.getNombre());
    } else if (producto.getStock() <= UMBRAL_STOCK_BAJO) {
        log.warn("Producto {} ({}) con stock bajo: {}",
                productoId, producto.getNombre(), producto.getStock());
    }

    log.info("Producto {} procesado correctamente (stock {}, precio {})",
            productoId, producto.getStock(), producto.getPrecio());
}
    public boolean eliminarProducto(Long id) {

        if (!productoRepository.existsById(id)) {
            return false;
        }

        productoRepository.deleteById(id);

        return true;
    }

    @Transactional
    public Producto descontarStock(Long id, Integer cantidad) {

        if (cantidad == null || cantidad <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad debe ser mayor a 0"
            );
        }

        Producto producto = productoRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Producto no encontrado"
                        )
                );

        if (producto.getStock() < cantidad) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Stock insuficiente para " + producto.getNombre()
            );
        }

        producto.setStock(
                producto.getStock() - cantidad
        );

        return productoRepository.save(producto);
    }
}
