package cl.duoc.pedidos360.rabbitmqadmin;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.AmqpAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import cl.duoc.pedidos360.rabbitmqadmin.controller.RabbitAdminController;
import cl.duoc.pedidos360.rabbitmqadmin.service.RabbitAdminService;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.*;

@WebMvcTest(RabbitAdminController.class)
@Import(RabbitAdminService.class)
class RabbitAdminApiTests {
    @Autowired MockMvc mvc;
    @MockitoBean AmqpAdmin admin;

    @Test void crearYEliminarQueues() throws Exception {
        mvc.perform(post("/api/rabbitmq/queues").contentType("application/json")
                .content("{\"nombre\":\"prueba.queue\",\"durable\":true}")).andExpect(status().isOk());
        mvc.perform(delete("/api/rabbitmq/queues/prueba.queue")).andExpect(status().isOk());
        verify(admin).declareQueue(argThat(q -> q.getName().equals("prueba.queue") && q.isDurable()));
        verify(admin).deleteQueue("prueba.queue");
    }
    @Test void crearYEliminarExchanges() throws Exception {
        mvc.perform(post("/api/rabbitmq/exchanges").contentType("application/json")
                .content("{\"nombre\":\"prueba.exchange\"}")).andExpect(status().isOk());
        mvc.perform(delete("/api/rabbitmq/exchanges/prueba.exchange")).andExpect(status().isOk());
        verify(admin).declareExchange(argThat(e -> e.getName().equals("prueba.exchange")));
        verify(admin).deleteExchange("prueba.exchange");
    }
    @Test void crearYEliminarBindings() throws Exception {
        String body = "{\"cola\":\"prueba.queue\",\"exchange\":\"prueba.exchange\",\"routingKey\":\"prueba.key\"}";
        mvc.perform(post("/api/rabbitmq/bindings").contentType("application/json").content(body))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/rabbitmq/bindings").contentType("application/json").content(body))
                .andExpect(status().isOk());
        verify(admin).declareBinding(argThat(b -> b.getRoutingKey().equals("prueba.key")));
        verify(admin).removeBinding(argThat(b -> b.getRoutingKey().equals("prueba.key")));
    }
    @Test void nombresVaciosSonRechazadosSinLlamarBroker() throws Exception {
        for (String path : new String[]{"queues", "exchanges"}) {
            mvc.perform(post("/api/rabbitmq/" + path).contentType("application/json")
                    .content("{\"nombre\":\" \"}")).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/rabbitmq/bindings").contentType("application/json")
                .content("{\"cola\":\"\",\"exchange\":\"x\",\"routingKey\":\"k\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(admin);
    }
}
