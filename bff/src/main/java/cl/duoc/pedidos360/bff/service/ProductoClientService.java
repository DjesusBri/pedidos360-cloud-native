package cl.duoc.pedidos360.bff.service;

import org.springframework.beans.factory.annotation.Value;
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
}