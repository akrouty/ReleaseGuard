package com.releaseguard.release.event;
import com.releaseguard.events.Events;
import com.releaseguard.release.config.RabbitTopology;
import com.releaseguard.release.service.CompletionService;
import tools.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
@Component
public class CompletionListener {
    private final ObjectMapper json;
    private final CompletionService service;
    public CompletionListener(ObjectMapper json,CompletionService service) { this.json=json; this.service=service; }
    @RabbitListener(queues=RabbitTopology.QUEUE)
    public void receive(Message message) {
        service.complete(json.readValue(message.getBody(),Events.Completed.class));
    }
}
