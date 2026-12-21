package com.releaseguard.evaluation.service;
import com.releaseguard.evaluation.repository.OutboxRepository;
import com.releaseguard.evaluation.entity.OutboxMessage;
import com.releaseguard.events.Events;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import org.slf4j.*;
@Service
public class OutboxPublisher {
    private static final Logger log=LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxRepository repository;
    private final RabbitTemplate rabbit;
    public OutboxPublisher(OutboxRepository repository,RabbitTemplate rabbit) {
        this.repository=repository; this.rabbit=rabbit;
    }
    // Broker confirmation precedes marking SENT. A crash can cause a duplicate delivery.
    @Scheduled(fixedDelay=2000) @Transactional
    public void publish() {
        for(OutboxMessage row:repository.findTop20ByStateAndNextAttemptLessThanEqualOrderByNextAttempt("PENDING",Instant.now())) {
            try {
                MessageProperties props=new MessageProperties();
                props.setContentType(MessageProperties.CONTENT_TYPE_JSON);
                props.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
                props.setMessageId(row.getId());
                CorrelationData correlation=new CorrelationData(row.getId());
                rabbit.send(Events.EXCHANGE,row.getRoutingKey(),
                    new Message(row.getPayload().getBytes(StandardCharsets.UTF_8),props),correlation);
                var confirm=correlation.getFuture().get(5,TimeUnit.SECONDS);
                if(!confirm.isAck() || correlation.getReturned()!=null) throw new IllegalStateException("Broker did not route event");
                row.sent();
            } catch(Exception e) {
                if(e instanceof InterruptedException) Thread.currentThread().interrupt();
                row.failed();
                log.warn("Outbox publication failed for event {} attempt {} ({}, at {})",row.getId(),row.getAttempts(),e.getClass().getSimpleName(),e.getStackTrace().length==0 ? "unknown" : e.getStackTrace()[0].toString());
            }
        }
    }
    @Transactional
    public void retry(String id) { repository.findById(id).ifPresent(OutboxMessage::retry); }
}
