
package cl.duoc.pedidos360.productos.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import cl.duoc.pedidos360.productos.model.Producto;
import cl.duoc.pedidos360.productos.repository.ProductoRepository;

@Service
public class ProductoService {

    private final ProductoRepository productoRepository;
    private final ProductoEventPublisher productoEventPublisher;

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
