package com.releaseguard.release.service;

import com.releaseguard.events.Events;
import com.releaseguard.release.entity.Approval;
import com.releaseguard.release.model.WorkflowStatus;
import com.releaseguard.release.repository.*;
import com.releaseguard.security.CurrentUser;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ApprovalService {
    public enum Decision { APPROVE, REJECT }
    public record View(Long id,Long submissionId,String decision,String reviewedBy,Instant reviewedAt,String comment) {}
    private final ReleaseSubmissionRepository submissions;
    private final ApprovalRepository approvals;
    public ApprovalService(ReleaseSubmissionRepository submissions,ApprovalRepository approvals) {
        this.submissions=submissions; this.approvals=approvals;
    }
    @Transactional
    public View review(Long id,Decision decision,String comment) {
        String subject=CurrentUser.subject();
        var s=submissions.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        // Legacy requests have no trustworthy requester identity.
        if (s.getRequestedBy()==null || s.getRequestedBy().equals("UNAUTHENTICATED"))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Requester identity unavailable");
        if (subject.equals(s.getRequestedBy()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"A distinct reviewer is required");
        if (s.getWorkflowStatus()!=WorkflowStatus.AWAITING_APPROVAL || s.getVerdict()!=Events.Verdict.PASS)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Submission is not eligible for review");
        if (decision==null || comment==null || comment.isBlank() || comment.length()>1000)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Decision and comment required");
        var a=approvals.save(new Approval(id,decision.name(),subject,Instant.now(),comment));
        s.setWorkflowStatus(decision==Decision.APPROVE ? WorkflowStatus.AUTHORIZED : WorkflowStatus.REJECTED);
        return new View(a.getId(),id,a.getDecision(),a.getReviewedBy(),a.getReviewedAt(),a.getComment());
    }
}
