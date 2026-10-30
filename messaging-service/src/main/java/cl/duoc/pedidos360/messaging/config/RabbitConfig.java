package cl.duoc.pedidos360.messaging.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import static cl.duoc.pedidos360.messaging.config.RabbitNames.*;

@Configuration
public class RabbitConfig {
    @Bean public DirectExchange commandDirect() { return new DirectExchange(DIRECT, true, false); }
    @Bean public TopicExchange commandTopic() { return new TopicExchange(TOPIC, true, false); }
    @Bean public DirectExchange commandDeadLetter() { return new DirectExchange(DLX, true, false); }

    @Bean public Queue emailQueue() { return mainQueue(EMAIL_QUEUE, EMAIL_KEY); }
    @Bean public Queue kitchenQueue() { return mainQueue(KITCHEN_QUEUE, KITCHEN_KEY); }
    @Bean public Queue invoiceQueue() { return mainQueue(INVOICE_QUEUE, INVOICE_KEY); }
    @Bean public Queue emailDlq() { return QueueBuilder.durable(EMAIL_DLQ).build(); }
    @Bean public Queue kitchenDlq() { return QueueBuilder.durable(KITCHEN_DLQ).build(); }
    @Bean public Queue invoiceDlq() { return QueueBuilder.durable(INVOICE_DLQ).build(); }

    @Bean public Binding emailDirectBinding() { return BindingBuilder.bind(emailQueue()).to(commandDirect()).with(EMAIL_KEY); }
    @Bean public Binding kitchenDirectBinding() { return BindingBuilder.bind(kitchenQueue()).to(commandDirect()).with(KITCHEN_KEY); }
    @Bean public Binding invoiceDirectBinding() { return BindingBuilder.bind(invoiceQueue()).to(commandDirect()).with(INVOICE_KEY); }
    @Bean public Binding emailTopicBinding() { return BindingBuilder.bind(emailQueue()).to(commandTopic()).with(EMAIL_PATTERN); }
    @Bean public Binding kitchenTopicBinding() { return BindingBuilder.bind(kitchenQueue()).to(commandTopic()).with(KITCHEN_PATTERN); }
    @Bean public Binding invoiceTopicBinding() { return BindingBuilder.bind(invoiceQueue()).to(commandTopic()).with(INVOICE_PATTERN); }
    @Bean public Binding emailDeadBinding() { return BindingBuilder.bind(emailDlq()).to(commandDeadLetter()).with(EMAIL_KEY); }
    @Bean public Binding kitchenDeadBinding() { return BindingBuilder.bind(kitchenDlq()).to(commandDeadLetter()).with(KITCHEN_KEY); }
    @Bean public Binding invoiceDeadBinding() { return BindingBuilder.bind(invoiceDlq()).to(commandDeadLetter()).with(INVOICE_KEY); }

    private Queue mainQueue(String name, String key) {
        return QueueBuilder.durable(name).deadLetterExchange(DLX).deadLetterRoutingKey(key).build();
    }
}
