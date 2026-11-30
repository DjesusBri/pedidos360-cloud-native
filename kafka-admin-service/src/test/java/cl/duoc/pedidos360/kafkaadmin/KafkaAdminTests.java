package cl.duoc.pedidos360.kafkaadmin;
import java.util.*;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.apache.kafka.clients.admin.AdminClient;
import cl.duoc.pedidos360.kafkaadmin.dto.*;
import cl.duoc.pedidos360.kafkaadmin.service.KafkaAdminService;
import cl.duoc.pedidos360.kafkaadmin.config.TopicProvisioner;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class KafkaAdminTests {
    @Test void validatesTopicInputAndConfig() {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = factory.getValidator();
            assertFalse(validator.validate(new CreateTopicRequest("", 0, (short) 0, Map.of())).isEmpty());
            assertFalse(validator.validate(new TopicConfigRequest(Map.of("retention.ms", ""))).isEmpty());
            assertTrue(validator.validate(new CreateTopicRequest("orders.events", 3, (short) 1, Map.of())).isEmpty());
        }
    }
    @Test void internalTopicsAndInvalidNamesNeverReachBroker() {
        var admin = mock(AdminClient.class);
        var service = new KafkaAdminService(admin);
        assertThrows(IllegalArgumentException.class, () -> service.delete("__consumer_offsets"));
        assertThrows(IllegalArgumentException.class, () -> service.delete(".."));
        assertThrows(IllegalArgumentException.class, () -> service.create(new CreateTopicRequest("a", 0, (short) 1, null)));
        verifyNoInteractions(admin);
    }
    @Test void provisionerCreatesOnlyMissingTopicsWithRequestedSettings() {
        var service = mock(KafkaAdminService.class);
        when(service.topics()).thenReturn(List.of("orders.events", "audit.timeline"));
        new TopicProvisioner(service).run(null);
        verify(service, times(2)).create(argThat(r -> r.name().endsWith(".DLT") && r.partitions() == 3
                && r.replicationFactor() == 1 && "604800000".equals(r.configs().get("retention.ms"))));
        verify(service, never()).delete(anyString());
        verify(service, never()).configure(anyString(), anyMap());
        when(service.topics()).thenReturn(TopicProvisioner.definitions().stream().map(CreateTopicRequest::name).toList());
        clearInvocations(service);
        new TopicProvisioner(service).run(null);
        verify(service, never()).create(any());
    }
}
