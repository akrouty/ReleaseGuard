package com.releaseguard.evaluation.config;
import com.releaseguard.events.Events;
import org.springframework.amqp.core.*;
import org.springframework.context.annotation.*;
@Configuration
public class RabbitTopology {
    public static final String QUEUE="releaseguard.requested";
    @Bean TopicExchange events() { return new TopicExchange(Events.EXCHANGE,true,false); }
    @Bean DirectExchange deadLetters() { return new DirectExchange("releaseguard.dead",true,false); }
    @Bean Queue inputQueue() {
        return QueueBuilder.durable(QUEUE).deadLetterExchange("releaseguard.dead").deadLetterRoutingKey(QUEUE).build();
    }
    @Bean Queue deadQueue() { return QueueBuilder.durable(QUEUE+".dead").build(); }
    @Bean Binding inputBinding(Queue inputQueue,TopicExchange events) {
        return BindingBuilder.bind(inputQueue).to(events).with(Events.REQUESTED);
    }
    @Bean Binding deadBinding(Queue deadQueue,DirectExchange deadLetters) {
        return BindingBuilder.bind(deadQueue).to(deadLetters).with(QUEUE);
    }
}
