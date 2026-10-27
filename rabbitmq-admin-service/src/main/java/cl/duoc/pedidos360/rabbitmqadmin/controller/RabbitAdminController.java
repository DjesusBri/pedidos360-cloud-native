package cl.duoc.pedidos360.rabbitmqadmin.controller;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import cl.duoc.pedidos360.rabbitmqadmin.dto.BindingRequest;
import cl.duoc.pedidos360.rabbitmqadmin.dto.ExchangeRequest;
import cl.duoc.pedidos360.rabbitmqadmin.dto.QueueRequest;
import cl.duoc.pedidos360.rabbitmqadmin.service.RabbitAdminService;

@RestController
@RequestMapping("/api/rabbitmq")
public class RabbitAdminController {

    private final RabbitAdminService rabbitAdminService;

    public RabbitAdminController(RabbitAdminService rabbitAdminService) {
        this.rabbitAdminService = rabbitAdminService;
    }

    @PostMapping("/queues")
    public ResponseEntity<Map<String, String>> crearCola(
            @Valid @RequestBody QueueRequest request) {

        rabbitAdminService.crearCola(
                request.getNombre(),
                Boolean.TRUE.equals(request.getDurable())
        );

        return ResponseEntity.ok(
                Map.of("mensaje", "Cola creada correctamente")
        );
    }

    @DeleteMapping("/queues/{nombre}")
    public ResponseEntity<Map<String, String>> eliminarCola(
            @PathVariable String nombre) {

        rabbitAdminService.eliminarCola(nombre);

        return ResponseEntity.ok(
                Map.of("mensaje", "Cola eliminada correctamente")
        );
    }

    @PostMapping("/exchanges")
    public ResponseEntity<Map<String, String>> crearExchange(
            @Valid @RequestBody ExchangeRequest request) {

        rabbitAdminService.crearExchange(
                request.getNombre(),
                Boolean.TRUE.equals(request.getDurable())
        );

        return ResponseEntity.ok(
                Map.of("mensaje", "Exchange creado correctamente")
        );
    }

    @DeleteMapping("/exchanges/{nombre}")
    public ResponseEntity<Map<String, String>> eliminarExchange(
            @PathVariable String nombre) {

        rabbitAdminService.eliminarExchange(nombre);

        return ResponseEntity.ok(
                Map.of("mensaje", "Exchange eliminado correctamente")
        );
    }

    @PostMapping("/bindings")
    public ResponseEntity<Map<String, String>> crearBinding(
            @Valid @RequestBody BindingRequest request) {

        rabbitAdminService.crearBinding(
                request.getCola(),
                request.getExchange(),
                request.getRoutingKey()
        );

        return ResponseEntity.ok(
                Map.of("mensaje", "Binding creado correctamente")
        );
    }

    @DeleteMapping("/bindings")
    public ResponseEntity<Map<String, String>> eliminarBinding(
            @Valid @RequestBody BindingRequest request) {

        rabbitAdminService.eliminarBinding(
                request.getCola(),
                request.getExchange(),
                request.getRoutingKey()
        );

        return ResponseEntity.ok(
                Map.of("mensaje", "Binding eliminado correctamente")
        );
    }
}