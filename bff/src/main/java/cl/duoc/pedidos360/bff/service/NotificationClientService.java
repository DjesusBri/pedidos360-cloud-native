package cl.duoc.pedidos360.bff.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class NotificationClientService {
    private final RestClient client;
    private final String url;
    public NotificationClientService(RestClient client, @Value("${messaging.service.url}") String url) {
        this.client = client;
        this.url = url;
    }
    public String notifications(String usuario) {
        return client.get().uri(url + "/internal/notifications?usuario={usuario}", usuario)
                .retrieve().body(String.class);
    }
}
