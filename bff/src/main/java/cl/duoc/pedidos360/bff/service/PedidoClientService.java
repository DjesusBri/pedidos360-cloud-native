package cl.duoc.pedidos360.bff.service;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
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

    public String listarPedidosPorUsuario(String usuario) {

        return restClient
                .get()
                .uri(
                        pedidosServiceUrl
                                + "/api/pedidos/por-usuario?usuario={usuario}",
                        usuario
                )
                .retrieve()
                .body(String.class);
    }

    public ResponseEntity<String> obtenerPedido(Long id) {

        ResponseEntity<String> respuesta =
                restClient
                        .get()
                        .uri(pedidosServiceUrl + "/api/pedidos/" + id)
                        .retrieve()
                        .toEntity(String.class);

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .body(respuesta.getBody());
    }

    public ResponseEntity<String> crearPedido(
            Map<String, Object> pedido) {

        ResponseEntity<String> respuesta =
                restClient
                        .post()
                        .uri(pedidosServiceUrl + "/api/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(pedido)
                        .retrieve()
                        .toEntity(String.class);

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .body(respuesta.getBody());
    }

    public ResponseEntity<String> actualizarPedido(
            Long id,
            Map<String, Object> pedido) {

        ResponseEntity<String> respuesta =
                restClient
                        .put()
                        .uri(pedidosServiceUrl + "/api/pedidos/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(pedido)
                        .retrieve()
                        .toEntity(String.class);

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .body(respuesta.getBody());
    }

    public ResponseEntity<String> cambiarEstado(Long id, Map<String, Object> request) {

        ResponseEntity<String> respuesta =
                restClient
                        .put()
                        .uri(pedidosServiceUrl + "/api/pedidos/{id}/estado", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(request)
                        .retrieve()
                        .toEntity(String.class);

        return ResponseEntity
                .status(respuesta.getStatusCode())
                .body(respuesta.getBody());
    }
}