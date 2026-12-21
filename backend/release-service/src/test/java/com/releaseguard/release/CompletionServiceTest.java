package com.releaseguard.release;
import com.releaseguard.release.entity.ReleaseSubmission;
import com.releaseguard.release.model.WorkflowStatus;
import com.releaseguard.release.repository.ReleaseSubmissionRepository;
import com.releaseguard.release.service.CompletionService;
import com.releaseguard.events.Events.*;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
class CompletionServiceTest {
    private final ReleaseSubmissionRepository repository=mock(ReleaseSubmissionRepository.class);
    private final CompletionService service=new CompletionService(repository);
    private final ReleaseSubmission submission=new ReleaseSubmission();
    private Completed event(Verdict verdict,boolean approval) {
        return new Completed("completion",1,Instant.now(),"request","EvaluationCompleted",1L,2L,3L,verdict,approval);
    }
    private void setup(boolean approval) {
        submission.setPolicyId(3L); submission.setRequestEventId("request");
        submission.setManualApprovalRequired(approval); submission.setWorkflowStatus(WorkflowStatus.PENDING);
        when(repository.lockById(1L)).thenReturn(Optional.of(submission));
    }
    @Test void passRequiresApprovalAndDuplicateIsHarmless() {
        setup(true); service.complete(event(Verdict.PASS,true));
        assertEquals(WorkflowStatus.AWAITING_APPROVAL,submission.getWorkflowStatus());
        service.complete(event(Verdict.PASS,true));
        assertThrows(AmqpRejectAndDontRequeueException.class,()->service.complete(event(Verdict.FAIL,true)));
    }
    @Test void failuresCannotAuthorize() {
        setup(false); service.complete(event(Verdict.INCOMPLETE,false));
        assertEquals(WorkflowStatus.BLOCKED,submission.getWorkflowStatus());
    }
    @Test void passWithoutApprovalAuthorizes() {
        setup(false); service.complete(event(Verdict.PASS,false));
        assertEquals(WorkflowStatus.AUTHORIZED,submission.getWorkflowStatus());
    }
}
