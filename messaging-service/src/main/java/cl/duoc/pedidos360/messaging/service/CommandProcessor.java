package cl.duoc.pedidos360.messaging.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import cl.duoc.pedidos360.messaging.dto.MessageEnvelope;
import cl.duoc.pedidos360.messaging.model.CommandResult;
import cl.duoc.pedidos360.messaging.repository.CommandResultRepository;

@Service
public class CommandProcessor {
    private final CommandResultRepository results;
    public CommandProcessor(CommandResultRepository results) { this.results = results; }

    @Transactional
    public void process(MessageEnvelope command) {
        String fingerprint = fingerprint(command.payload().toString());
        var existing = results.findById(command.eventId() + ":" + command.type());
        if (existing.isPresent()) {
            if (!existing.get().getFingerprint().equals(fingerprint)) {
                throw new IllegalArgumentException("eventId reutilizado con otro payload");
            }
            return;
        }
        String text = switch (command.type()) {
            case MessageEnvelope.EMAIL -> switch (command.payload().estadoNuevo()) {
                case "CREADO" -> "Su pedido fue creado.";
                case "ACEPTADO" -> "Su pedido fue aceptado.";
                case "EN_PREPARACION" -> "Su pedido está en preparación.";
                case "DESPACHADO" -> "Su pedido fue despachado.";
                case "ENTREGADO" -> "Su pedido fue entregado.";
                case "CANCELADO" -> "Su pedido fue cancelado.";
                default -> throw new IllegalArgumentException("Estado no soportado");
            };
            case MessageEnvelope.KITCHEN -> {
                if (!"ACEPTADO".equals(command.payload().estadoNuevo()))
                    throw new IllegalArgumentException("Ticket requiere pedido aceptado");
                yield "Ticket de cocina para pedido #" + command.payload().pedidoId();
            }
            case MessageEnvelope.INVOICE -> {
                if (!"ENTREGADO".equals(command.payload().estadoNuevo()))
                    throw new IllegalArgumentException("Comprobante requiere pedido entregado");
                yield "Comprobante interno (no tributario) de pedido #" + command.payload().pedidoId();
            }
            default -> throw new IllegalArgumentException("Tipo no soportado");
        };
        // El resultado ES el efecto persistente de la demo: notificacion, ticket o comprobante.
        // Clave primaria y efecto se guardan atomicamente; una carrera provoca rollback.
        results.saveAndFlush(new CommandResult(command, text, fingerprint));
    }

    private static String fingerprint(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
