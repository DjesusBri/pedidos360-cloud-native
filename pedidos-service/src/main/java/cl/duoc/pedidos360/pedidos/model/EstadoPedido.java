package cl.duoc.pedidos360.pedidos.model;

import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public enum EstadoPedido {
    CREADO, ACEPTADO, EN_PREPARACION, DESPACHADO, ENTREGADO, CANCELADO;

    public static EstadoPedido parse(String value) {
        try {
            return valueOf(value == null ? "" : value.replace("EN_PREPARACIÓN", "EN_PREPARACION"));
        } catch (IllegalArgumentException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Estado de pedido invalido");
        }
    }

    public void validarTransicion(EstadoPedido destino) {
        if (this == destino) return;
        Set<EstadoPedido> permitidos = switch (this) {
            case CREADO -> Set.of(ACEPTADO, CANCELADO);
            case ACEPTADO -> Set.of(EN_PREPARACION, CANCELADO);
            case EN_PREPARACION -> Set.of(DESPACHADO, CANCELADO);
            case DESPACHADO -> Set.of(ENTREGADO, CANCELADO);
            default -> Set.of();
        };
        if (!permitidos.contains(destino)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Transicion no permitida: " + this + " -> " + destino);
        }
    }
}
