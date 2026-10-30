package cl.duoc.pedidos360.pedidos.service;

import java.util.Map;
import cl.duoc.pedidos360.pedidos.model.EventoPedido;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class MessagingClientService {
    private final RestClient client;

    public MessagingClientService(@Value("${messaging.service.url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(20000);
        client = RestClient.builder().baseUrl(url).requestFactory(factory).build();
    }

    public void enviar(EventoPedido evento) {
        client.post().uri("/internal/order-events").body(Map.of(
                "type", "PEDIDO_ESTADO_CAMBIADO",
                "eventId", evento.getEventId(),
                "timestamp", evento.getTimestamp().toString(),
                "traceId", evento.getEventId(),
                "correlationId", evento.getEventId(),
                "payload", Map.of("pedidoId", evento.getPedidoId(),
                        "estadoAnterior", evento.getEstadoAnterior(),
                        "estadoNuevo", evento.getEstadoNuevo(),
                        "usuario", evento.getUsuario())
        )).retrieve().toBodilessEntity();
    }
}
