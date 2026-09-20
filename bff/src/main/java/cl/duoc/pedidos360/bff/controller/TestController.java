package cl.duoc.pedidos360.bff.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TestController {

    @GetMapping("/public/test")
    public String publicTest() {
        return "Endpoint público funcionando";
    }

    @GetMapping("/private/test")
    public String privateTest() {
        return "Endpoint protegido funcionando";
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.read')")
    @GetMapping("/pedidos/test")
    public String pedidosReadTest() {
        return "Scope pedidos.read validado correctamente";
    }

    @PreAuthorize("hasAuthority('SCOPE_pedidos.write')")
    @PostMapping("/pedidos/test")
    public String pedidosWriteTest() {
        return "Scope pedidos.write validado correctamente";
    }
}