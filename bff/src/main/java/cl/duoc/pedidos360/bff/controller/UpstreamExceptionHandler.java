package cl.duoc.pedidos360.bff.controller;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
public class UpstreamExceptionHandler {
    @ExceptionHandler(RestClientResponseException.class)
    public ResponseEntity<String> upstream(RestClientResponseException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(ex.getResponseBodyAsString());
    }
    @ExceptionHandler(ResourceAccessException.class)
    public ResponseEntity<Map<String, String>> unavailable(ResourceAccessException ex) {
        return ResponseEntity.status(503).body(Map.of("message", "Servicio temporalmente no disponible"));
    }
}
