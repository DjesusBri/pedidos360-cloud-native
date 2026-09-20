package cl.duoc.pedidos360.bff.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class PedidoClientService {

    private final RestClient restClient;
    private final String pedidosServiceUrl;

    public PedidoClientService(
            RestClient restClient,
            @Value("${pedidos.service.url}") String pedidosServiceUrl) {

        this.restClient = restClient;
        this.pedidosServiceUrl = pedidosServiceUrl;
    }

    public String listarPedidos() {
        return restClient
                .get()
                .uri(pedidosServiceUrl + "/api/pedidos")
                .retrieve()
                .body(String.class);
    }
}