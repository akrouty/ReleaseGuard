package com.releaseguard.evaluation.service;
import com.releaseguard.events.Events;
import com.releaseguard.evaluation.entity.*;
import com.releaseguard.evaluation.repository.*;
import com.releaseguard.evaluation.engine.DecisionEngine;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import java.time.Instant;
import java.util.*;
@Service
public class EvaluationService {
    private final EvaluationRepository evaluations;
    private final OutboxRepository outbox;
    private final DecisionEngine engine;
    private final ObjectMapper json;
    public EvaluationService(EvaluationRepository evaluations,OutboxRepository outbox,DecisionEngine engine,ObjectMapper json) {
        this.evaluations=evaluations; this.outbox=outbox; this.engine=engine; this.json=json;
    }
    private String fingerprint(Events.Request event) {
        try {
            var digest=java.security.MessageDigest.getInstance("SHA-256");
            return java.util.HexFormat.of().formatHex(digest.digest(
                json.writeValueAsString(event).getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch(java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    @Transactional
    public void evaluate(Events.Request event) {
        if(event==null || event.schemaVersion()!=1 || !"EvaluationRequested".equals(event.type()) ||
            event.eventId()==null || !event.eventId().equals(event.correlationId()) ||
            event.submissionId()==null || event.releaseId()==null || event.applicationId()==null ||
            event.environmentId()==null || event.requestedAt()==null || event.policy()==null || event.policy().id()==null)
            throw new AmqpRejectAndDontRequeueException("Invalid request envelope");
        var previous=evaluations.findBySubmissionId(event.submissionId());
        if(previous.isPresent()) {
            var e=previous.get();
            if(!java.util.Objects.equals(e.getRequestFingerprint(),fingerprint(event)) || !e.getReleaseId().equals(event.releaseId()) || !e.getPolicyVersionId().equals(event.policy().id()) ||
               !e.getEnvironmentId().equals(event.environmentId()) || !e.getApplicationId().equals(event.applicationId()) ||
               !e.getCommitSha().equals(event.commitSha()))
                throw new AmqpRejectAndDontRequeueException("Conflicting duplicate request");
            return;
        }
        var decision=engine.evaluate(event);
        var e=new Evaluation(event.submissionId(),event.releaseId(),event.applicationId(),event.environmentId(),
            event.policy().id(),event.commitSha(),event.requestedAt(),decision.verdict(),
            json.writeValueAsString(event.evidence()),json.writeValueAsString(event.policy()));
        e.setRequestFingerprint(fingerprint(event));
        for(var result:decision.results()) e.add(new RuleResult(e,result));
        e=evaluations.saveAndFlush(e);
        String id=UUID.randomUUID().toString();
        var completed=new Events.Completed(id,1,Instant.now(),event.eventId(),"EvaluationCompleted",
            event.submissionId(),e.getId(),event.policy().id(),decision.verdict(),event.policy().manualApprovalRequired());
        outbox.save(new OutboxMessage(id,Events.COMPLETED,json.writeValueAsString(completed)));
    }
}
