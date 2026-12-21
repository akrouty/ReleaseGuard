package com.releaseguard.release.service;
import com.releaseguard.events.Events;
import com.releaseguard.release.repository.ReleaseSubmissionRepository;
import com.releaseguard.release.model.WorkflowStatus;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class CompletionService {
    private final ReleaseSubmissionRepository submissions;
    public CompletionService(ReleaseSubmissionRepository submissions) { this.submissions=submissions; }
    @Transactional
    public void complete(Events.Completed event) {
        if(event==null || event.schemaVersion()!=1 || !"EvaluationCompleted".equals(event.type()) ||
            event.submissionId()==null || event.evaluationId()==null || event.verdict()==null)
            throw new AmqpRejectAndDontRequeueException("Invalid completion envelope");
        var s=submissions.lockById(event.submissionId())
            .orElseThrow(() -> new AmqpRejectAndDontRequeueException("Unknown submission"));
        if(!s.getPolicyId().equals(event.policyVersionId()) ||
           !java.util.Objects.equals(s.getRequestEventId(),event.correlationId()) ||
           s.isManualApprovalRequired()!=event.manualApprovalRequired())
            throw new AmqpRejectAndDontRequeueException("Completion does not match submission");
        if(s.getEvaluationId()!=null) {
            if(s.getEvaluationId().equals(event.evaluationId()) && s.getVerdict()==event.verdict()) return;
            throw new AmqpRejectAndDontRequeueException("Conflicting completion");
        }
        if(s.getWorkflowStatus()!=WorkflowStatus.PENDING) throw new AmqpRejectAndDontRequeueException("Invalid state");
        s.setEvaluationId(event.evaluationId()); s.setVerdict(event.verdict());
        s.setWorkflowStatus(event.verdict()!=Events.Verdict.PASS ? WorkflowStatus.BLOCKED :
            s.isManualApprovalRequired() ? WorkflowStatus.AWAITING_APPROVAL : WorkflowStatus.AUTHORIZED);
    }
}
