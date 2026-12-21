package com.releaseguard.evaluation.event;
import com.releaseguard.events.Events;
import com.releaseguard.evaluation.config.RabbitTopology;
import com.releaseguard.evaluation.service.EvaluationService;
import tools.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
@Component
public class RequestListener {
    private final ObjectMapper json;
    private final EvaluationService service;
    public RequestListener(ObjectMapper json,EvaluationService service) { this.json=json; this.service=service; }
    @RabbitListener(queues=RabbitTopology.QUEUE)
    public void receive(Message message) { service.evaluate(json.readValue(message.getBody(),Events.Request.class)); }
}
