package cl.duoc.pedidos360.kafkaadmin.service;
import java.util.*;
import java.util.concurrent.*;
import org.apache.kafka.clients.admin.*;
import org.apache.kafka.common.KafkaFuture;
import org.apache.kafka.common.config.ConfigResource;
import org.apache.kafka.common.errors.*;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import cl.duoc.pedidos360.kafkaadmin.dto.*;
import cl.duoc.pedidos360.kafkaadmin.dto.AdminDtos.*;

@Service
public class KafkaAdminService {
    private final AdminClient admin;
    public KafkaAdminService(AdminClient admin) { this.admin = admin; }
    public List<String> topics() {
        return await(admin.listTopics().names()).stream().sorted().toList();
    }
    public Topic topic(String name) {
        validateName(name);
        var description = await(admin.describeTopics(List.of(name)).allTopicNames()).get(name);
        var resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        var config = await(admin.describeConfigs(List.of(resource)).all()).get(resource);
        Map<String, String> values = new TreeMap<>();
        config.entries().stream().filter(e -> !e.isSensitive() && e.value() != null)
                .forEach(e -> values.put(e.name(), e.value()));
        return new Topic(name, description.isInternal(), description.partitions().stream()
                .map(p -> new Partition(p.partition(), p.leader() == null ? null : p.leader().id(),
                    p.replicas().stream().map(n -> n.id()).toList(),
                    p.isr().stream().map(n -> n.id()).toList())).toList(), values);
    }
    public void create(CreateTopicRequest request) {
        validateName(request.name());
        if (request.partitions() < 1 || request.replicationFactor() < 1) {
            throw new IllegalArgumentException("Particiones y réplicas deben ser positivas");
        }
        Map<String, String> configs = request.configs() == null ? Map.of() : request.configs();
        validateConfigs(configs);
        await(admin.createTopics(List.of(new NewTopic(request.name(), request.partitions(),
                request.replicationFactor()).configs(configs))).all());
        LoggerFactory.getLogger(getClass()).info("Topic created name={} partitions={} replicas={}",
                request.name(), request.partitions(), request.replicationFactor());
    }
    public void configure(String name, Map<String, String> configs) {
        validateName(name);
        if (configs == null || configs.isEmpty()) throw new IllegalArgumentException("Configuración vacía");
        validateConfigs(configs);
        var resource = new ConfigResource(ConfigResource.Type.TOPIC, name);
        Collection<AlterConfigOp> ops = configs.entrySet().stream().map(e ->
                new AlterConfigOp(new ConfigEntry(e.getKey(), e.getValue()), AlterConfigOp.OpType.SET)).toList();
        await(admin.incrementalAlterConfigs(Map.of(resource, ops)).all());
        LoggerFactory.getLogger(getClass()).info("Topic configuration updated name={} keys={}", name, configs.keySet());
    }
    public void delete(String name) {
        validateName(name);
        if (name.startsWith("__")) throw new IllegalArgumentException("No se pueden borrar topics internos");
        await(admin.deleteTopics(List.of(name)).all());
        LoggerFactory.getLogger(getClass()).info("Topic deleted name={}", name);
    }
    public List<GroupSummary> groups() {
        return await(admin.listGroups(ListGroupsOptions.forConsumerGroups()).all()).stream()
                .map(g -> new GroupSummary(g.groupId(), g.groupState().map(Object::toString).orElse("UNKNOWN")))
                .sorted(Comparator.comparing(GroupSummary::groupId)).toList();
    }
    public Group group(String id) {
        if (id == null || id.isBlank()) throw new IllegalArgumentException("Consumer group vacío");
        var description = await(admin.describeConsumerGroups(List.of(id)).all()).get(id);
        var offsets = await(admin.listConsumerGroupOffsets(id).partitionsToOffsetAndMetadata());
        return new Group(id, description.groupState().toString(), description.members().stream()
                .map(m -> new Member(m.consumerId(), m.clientId(), m.host(),
                    m.assignment().topicPartitions().stream()
                        .map(p -> new Assignment(p.topic(), p.partition())).toList())).toList(),
                offsets.entrySet().stream().filter(e -> e.getValue() != null)
                    .map(e -> new Offset(e.getKey().topic(), e.getKey().partition(), e.getValue().offset())).toList());
    }
    public static void validateName(String name) {
        if (name == null || name.isBlank() || name.length() > 249 || !name.matches("[a-zA-Z0-9._-]+")
                || name.equals(".") || name.equals("..")) {
            throw new IllegalArgumentException("Nombre de topic inválido");
        }
    }
    private void validateConfigs(Map<String, String> configs) {
        if (configs.entrySet().stream().anyMatch(e -> e.getKey() == null || e.getKey().isBlank()
                || e.getValue() == null || e.getValue().isBlank())) {
            throw new IllegalArgumentException("Nombre/valor de configuración vacío");
        }
    }
    private <T> T await(KafkaFuture<T> future) {
        try { return future.get(12, TimeUnit.SECONDS); }
        catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Operación Kafka interrumpida", ex);
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause();
            HttpStatus status = cause instanceof UnknownTopicOrPartitionException || cause instanceof GroupIdNotFoundException
                    ? HttpStatus.NOT_FOUND : cause instanceof TopicExistsException ? HttpStatus.CONFLICT
                    : cause instanceof InvalidConfigurationException || cause instanceof InvalidTopicException
                      || cause instanceof InvalidPartitionsException || cause instanceof InvalidReplicationFactorException
                    ? HttpStatus.BAD_REQUEST : HttpStatus.SERVICE_UNAVAILABLE;
            LoggerFactory.getLogger(getClass()).error("Kafka admin operation failed", cause);
            throw new ResponseStatusException(status, "Kafka no pudo completar la operación: " + cause.getClass().getSimpleName(), cause);
        } catch (java.util.concurrent.TimeoutException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Tiempo de espera Kafka agotado", ex);
        }
    }
}
