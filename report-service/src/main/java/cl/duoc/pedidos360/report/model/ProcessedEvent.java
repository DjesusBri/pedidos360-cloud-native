package cl.duoc.pedidos360.report.model;
import jakarta.persistence.*;
@Entity
@Table(name = "report_processed_events")
public class ProcessedEvent {
    @Id @Column(length = 100) private String eventId;
    @Column(length = 64, nullable = false) private String fingerprint;
    protected ProcessedEvent() {}
    public ProcessedEvent(String id, String fingerprint) { eventId = id; this.fingerprint = fingerprint; }
    public String getFingerprint() { return fingerprint; }
}
