package cl.duoc.pedidos360.bff.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class ProductoClientService {

    private final RestClient restClient;
    private final String productosServiceUrl;

    public ProductoClientService(
            RestClient restClient,
            @Value("${productos.service.url}") String productosServiceUrl) {

        this.restClient = restClient;
        this.productosServiceUrl = productosServiceUrl;
    }

    public String listarProductos() {

        return restClient
                .get()
                .uri(productosServiceUrl + "/api/productos")
                .retrieve()
                .body(String.class);
    }

    public ResponseEntity<String> crearProducto(
            Map<String, Object> producto) {

        ResponseEntity<String> respuesta =
                restClient
                        .post()
                        .uri(productosServiceUrl + "/api/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(producto)
                        .retrieve()
                        .toEntity(String.class);

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .body(respuesta.getBody());
    }

    public ResponseEntity<String> actualizarProducto(
            Long id,
            Map<String, Object> producto) {

        ResponseEntity<String> respuesta =
                restClient
                        .put()
                        .uri(productosServiceUrl + "/api/productos/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(producto)
                        .retrieve()
                        .toEntity(String.class);

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .body(respuesta.getBody());
    }

    public ResponseEntity<Void> eliminarProducto(Long id) {

        ResponseEntity<Void> respuesta =
                restClient
                        .delete()
                        .uri(productosServiceUrl + "/api/productos/" + id)
                        .retrieve()
                        .toBodilessEntity();

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .build();
    }
}