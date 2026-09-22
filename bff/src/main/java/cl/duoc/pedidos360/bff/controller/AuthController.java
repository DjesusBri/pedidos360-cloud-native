package cl.duoc.pedidos360.bff.controller;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bff/auth")
public class AuthController {

    @GetMapping("/me")
    public Map<String, Object> obtenerUsuarioActual(
            @AuthenticationPrincipal Jwt jwt,
            Authentication authentication) {

        Map<String, Object> respuesta =
                new LinkedHashMap<>();

        List<String> authorities =
                authentication
                        .getAuthorities()
                        .stream()
                        .map(
                            GrantedAuthority::getAuthority
                        )
                        .toList();

        respuesta.put(
                "nombre",
                jwt.getClaimAsString("name")
        );

        respuesta.put(
                "usuario",
                obtenerUsuarioDesdeJwt(jwt)
        );

        respuesta.put(
                "roles",
                jwt.getClaimAsStringList("roles")
        );

        respuesta.put(
                "scopes",
                jwt.getClaimAsString("scp")
        );

        respuesta.put(
                "authorities",
                authorities
        );

        respuesta.put(
                "tenantId",
                jwt.getClaimAsString("tid")
        );

        respuesta.put(
                "subject",
                jwt.getSubject()
        );

        return respuesta;
    }

    private String obtenerUsuarioDesdeJwt(Jwt jwt) {

        String usuario;

        usuario =
                jwt.getClaimAsString(
                    "preferred_username"
                );

        if (
            usuario != null &&
            !usuario.isBlank()
        ) {
            return usuario;
        }

        usuario =
                jwt.getClaimAsString("upn");

        if (
            usuario != null &&
            !usuario.isBlank()
        ) {
            return usuario;
        }

        usuario =
                jwt.getClaimAsString("email");

        if (
            usuario != null &&
            !usuario.isBlank()
        ) {
            return usuario;
        }

        usuario =
                jwt.getClaimAsString(
                    "unique_name"
                );

        if (
            usuario != null &&
            !usuario.isBlank()
        ) {
            return usuario;
        }

        return jwt.getSubject();
    }
}