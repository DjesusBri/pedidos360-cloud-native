package cl.duoc.pedidos360.bff.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class AnalyticsClientService {
    private final RestClient client;
    private final String auditUrl;
    private final String reportUrl;
    public AnalyticsClientService(RestClient client,
            @Value("${audit.service.url}") String auditUrl,
            @Value("${report.service.url}") String reportUrl) {
        this.client = client; this.auditUrl = auditUrl; this.reportUrl = reportUrl;
    }
    public String audit(Long pedidoId) {
        return client.get().uri(auditUrl + "/api/audit" + (pedidoId == null ? "" : "/pedido/" + pedidoId))
                .retrieve().body(String.class);
    }
    public String report(String metric) {
        return client.get().uri(reportUrl + "/api/report/{metric}", metric).retrieve().body(String.class);
    }
}
