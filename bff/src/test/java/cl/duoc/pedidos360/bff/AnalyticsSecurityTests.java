package cl.duoc.pedidos360.bff;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import cl.duoc.pedidos360.bff.config.SecurityConfig;
import cl.duoc.pedidos360.bff.controller.AnalyticsController;
import cl.duoc.pedidos360.bff.service.AnalyticsClientService;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;

@WebMvcTest(AnalyticsController.class)
@Import(SecurityConfig.class)
class AnalyticsSecurityTests {
    @Autowired MockMvc mvc;
    @MockitoBean AnalyticsClientService service;
    @MockitoBean JwtDecoder decoder;
    @Test void adminWithReadScopeCanReadBothApis() throws Exception {
        when(service.audit(null)).thenReturn("[]");
        when(service.report("resumen")).thenReturn("{}");
        for (String path : new String[]{"/audit", "/report/resumen"}) {
            mvc.perform(get("/api/bff" + path).with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_ADMIN"), new SimpleGrantedAuthority("SCOPE_pedidos.read"))))
                    .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("application/json"));
        }
    }
    @Test void otherRolesAndMissingScopeCannotReadAnalytics() throws Exception {
        for (String role : new String[]{"OPERADOR", "CLIENTE", "AUDITOR"}) {
            mvc.perform(get("/api/bff/audit").with(jwt().authorities(
                    new SimpleGrantedAuthority("ROLE_" + role), new SimpleGrantedAuthority("SCOPE_pedidos.read"))))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/bff/report/resumen").with(jwt().authorities(
                new SimpleGrantedAuthority("ROLE_ADMIN")))).andExpect(status().isForbidden());
        mvc.perform(get("/api/bff/audit")).andExpect(status().isUnauthorized());
        verifyNoInteractions(service);
    }
}
