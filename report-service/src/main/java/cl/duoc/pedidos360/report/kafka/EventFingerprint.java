package cl.duoc.pedidos360.report.kafka;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;
import cl.duoc.pedidos360.report.kafka.dto.OrderEvent;
@Component
public class EventFingerprint {
    private final JsonMapper mapper;
    public EventFingerprint(JsonMapper mapper) { this.mapper = mapper; }
    public String of(OrderEvent event) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(mapper.writeValueAsBytes(event)));
        } catch (NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
