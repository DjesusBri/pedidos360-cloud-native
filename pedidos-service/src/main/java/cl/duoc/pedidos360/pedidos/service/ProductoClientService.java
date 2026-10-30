package cl.duoc.pedidos360.pedidos.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;
import cl.duoc.pedidos360.pedidos.dto.ProductoResponse;

@Service
public class ProductoClientService {

    private final RestClient restClient;

    public ProductoClientService(
            @Value("${productos.service.url}") String productosServiceUrl) {

        var factory = new org.springframework.http.client.SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(10000);
        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .baseUrl(productosServiceUrl)
                .build();
    }

    public ProductoResponse obtenerProducto(Long id) {

        try {
            return restClient
                    .get()
                    .uri("/api/productos/{id}", id)
                    .retrieve()
                    .body(ProductoResponse.class);

        } catch (HttpClientErrorException.NotFound ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El producto " + id + " no existe"
            );
        }
    }
    public ProductoResponse descontarStock(
        Long productoId,
        Integer cantidad) {

    return restClient
            .put()
            .uri(
                "/api/productos/{id}/descontar-stock",
                productoId
            )
            .body(
                Map.of(
                    "cantidad",
                    cantidad
                )
            )
            .retrieve()
            .body(ProductoResponse.class);
}

    public void descontarPedido(cl.duoc.pedidos360.pedidos.model.Pedido pedido, java.util.UUID eventId) {
        restClient.post().uri("/internal/stock/pedidos")
                .body(Map.of("eventId", eventId.toString(), "pedidoId", pedido.getId(),
                        "items", pedido.getItems().stream().map(item -> Map.of(
                                "productoId", item.getProductoId(), "cantidad", item.getCantidad())).toList()))
                .retrieve().toBodilessEntity();
    }
}
