package cl.duoc.pedidos360.productos.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.TreeMap;
import java.util.ArrayList;
import cl.duoc.pedidos360.productos.dto.DescontarPedidoRequest;
import cl.duoc.pedidos360.productos.model.DescuentoPedido;
import cl.duoc.pedidos360.productos.model.Producto;
import cl.duoc.pedidos360.productos.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class StockPedidoService {
    private final ProductoRepository productos;
    private final DescuentoPedidoRepository descuentos;

    public StockPedidoService(ProductoRepository productos, DescuentoPedidoRepository descuentos) {
        this.productos = productos;
        this.descuentos = descuentos;
    }

    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void descontar(DescontarPedidoRequest request) {
        var cantidades = new TreeMap<Long, Integer>();
        request.items().forEach(item ->
                cantidades.merge(item.productoId(), item.cantidad(), Math::addExact));
        String huella = huella(cantidades.toString());
        if (yaAplicado(request, huella)) return;
        var bloqueados = new ArrayList<Producto>();
        cantidades.forEach((id, cantidad) -> {
            var producto = productos.findLockedById(id).orElseThrow(() ->
                    new ResponseStatusException(HttpStatus.NOT_FOUND, "Producto no encontrado: " + id));
            bloqueados.add(producto);
        });
        // La espera por los locks puede haber permitido que otro request confirmara.
        if (yaAplicado(request, huella)) return;
        for (var producto : bloqueados) {
            if (producto.getStock() < cantidades.get(producto.getId())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Stock insuficiente para " + producto.getNombre());
            }
        }
        // La clave unica se confirma en la misma transaccion que todos los descuentos.
        // Una carrera concurrente revierte por completo al perdedor.
        descuentos.saveAndFlush(new DescuentoPedido(request.pedidoId(), request.eventId().toString(), huella));
        bloqueados.forEach(producto -> producto.setStock(
                producto.getStock() - cantidades.get(producto.getId())));
        productos.saveAll(bloqueados);
    }

    private boolean yaAplicado(DescontarPedidoRequest request, String huella) {
        var existente = descuentos.findById(request.pedidoId());
        if (existente.isPresent()) {
            if (!existente.get().getHuella().equals(huella)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Pedido ya descontado con otros items");
            }
            return true; // persiste despues de reinicios
        }
        var mismoEvento = descuentos.findByEventId(request.eventId().toString());
        if (mismoEvento.isPresent()) {
            // Puede confirmarse entre las dos consultas bajo READ_COMMITTED.
            if (mismoEvento.get().getId().equals(request.pedidoId())
                    && mismoEvento.get().getHuella().equals(huella)) return true;
            throw new ResponseStatusException(HttpStatus.CONFLICT, "eventId utilizado por otro pedido");
        }
        return false;
    }

    private static String huella(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
