package cl.duoc.pedidos360.bff;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import cl.duoc.pedidos360.bff.config.SecurityConfig;
import cl.duoc.pedidos360.bff.controller.BffController;
import cl.duoc.pedidos360.bff.service.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;

@WebMvcTest(BffController.class)
@Import(SecurityConfig.class)
class BffMessagingSecurityTests {
    @Autowired MockMvc mvc;
    @MockitoBean ProductoClientService productos;
    @MockitoBean PedidoClientService pedidos;
    @MockitoBean NotificationClientService notifications;
    @MockitoBean JwtDecoder decoder;

    @Test void operadorConScopePuedeCambiarEstado() throws Exception {
        when(pedidos.cambiarEstado(eq(1L), anyMap())).thenReturn(ResponseEntity.ok("{}"));
        mvc.perform(put("/api/bff/pedidos/1/estado")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR"),
                        new SimpleGrantedAuthority("SCOPE_pedidos.write")))
                .contentType("application/json").content("{\"estado\":\"ACEPTADO\",\"eventId\":\"id\"}"))
                .andExpect(status().isOk());
    }
    @Test void clienteYAuditorNoPuedenCambiarEstado() throws Exception {
        for (String role : new String[]{"CLIENTE", "AUDITOR"}) {
            mvc.perform(put("/api/bff/pedidos/1/estado")
                    .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_" + role),
                            new SimpleGrantedAuthority("SCOPE_pedidos.write")))
                    .contentType("application/json").content("{}")).andExpect(status().isForbidden());
        }
        verifyNoInteractions(pedidos);
    }
    @Test void operadorSinScopeNoPuedeCambiarEstado() throws Exception {
        mvc.perform(put("/api/bff/pedidos/1/estado")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_OPERADOR")))
                .contentType("application/json").content("{}")).andExpect(status().isForbidden());
    }
    @Test void notificacionesUsanUsuarioDelJwtNoParametroManipulado() throws Exception {
        when(notifications.notifications("cliente")).thenReturn("[]");
        mvc.perform(get("/api/bff/notificaciones?usuario=otro")
                .with(jwt().jwt(j -> j.claim("preferred_username", "cliente"))
                        .authorities(new SimpleGrantedAuthority("ROLE_CLIENTE"),
                                new SimpleGrantedAuthority("SCOPE_pedidos.read"))))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
        verify(notifications).notifications("cliente");
        verify(notifications, never()).notifications("otro");
    }
    @Test void preflightSiguePermitido() throws Exception {
        mvc.perform(options("/api/bff/pedidos/1/estado")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "PUT")
                .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk());
    }
    @Test void sinJwtNoAccedeANotificaciones() throws Exception {
        mvc.perform(get("/api/bff/notificaciones")).andExpect(status().isUnauthorized());
    }
}
