package cl.duoc.pedidos360.kafkaadmin.dto;
import java.util.*;
public final class AdminDtos {
    private AdminDtos() {}
    public record Partition(int partition, Integer leader, List<Integer> replicas, List<Integer> inSyncReplicas) {}
    public record Topic(String name, boolean internal, List<Partition> partitions, Map<String, String> configs) {}
    public record GroupSummary(String groupId, String state) {}
    public record Assignment(String topic, int partition) {}
    public record Member(String consumerId, String clientId, String host, List<Assignment> assignments) {}
    public record Offset(String topic, int partition, long offset) {}
    public record Group(String groupId, String state, List<Member> members, List<Offset> offsets) {}
}
