package cl.duoc.pedidos360.kafkaadmin.controller;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import cl.duoc.pedidos360.kafkaadmin.service.KafkaAdminService;
import cl.duoc.pedidos360.kafkaadmin.dto.*;
import cl.duoc.pedidos360.kafkaadmin.dto.AdminDtos.*;

@RestController
@RequestMapping("/api/kafka")
public class KafkaAdminController {
    private final KafkaAdminService service;
    public KafkaAdminController(KafkaAdminService service) { this.service = service; }
    @GetMapping("/topics") public List<String> topics() { return service.topics(); }
    @GetMapping("/topics/{name}") public Topic topic(@PathVariable String name) { return service.topic(name); }
    @PostMapping("/topics") @ResponseStatus(HttpStatus.CREATED)
    public void create(@Valid @RequestBody CreateTopicRequest body) { service.create(body); }
    @PutMapping("/topics/{name}/config") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void configure(@PathVariable String name, @Valid @RequestBody TopicConfigRequest body) {
        service.configure(name, body.configs());
    }
    @DeleteMapping("/topics/{name}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String name) { service.delete(name); }
    @GetMapping("/consumer-groups") public List<GroupSummary> groups() { return service.groups(); }
    @GetMapping("/consumer-groups/{groupId}")
    public Group group(@PathVariable String groupId) { return service.group(groupId); }
}
