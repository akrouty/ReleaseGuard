package com.releaseguard.release;
import com.releaseguard.events.Events;
import com.releaseguard.release.entity.*;
import com.releaseguard.release.model.WorkflowStatus;
import com.releaseguard.release.repository.*;
import com.releaseguard.release.service.ApprovalService;
import org.junit.jupiter.api.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ApprovalServiceTest {
    final ReleaseSubmissionRepository submissions=mock(ReleaseSubmissionRepository.class);
    final ApprovalRepository approvals=mock(ApprovalRepository.class);
    final ApprovalService service=new ApprovalService(submissions,approvals);
    final ReleaseSubmission submission=new ReleaseSubmission();
    @BeforeEach void setup() {
        var jwt=Jwt.withTokenValue("test").header("alg","RS256").subject("reviewer").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,java.util.List.of()));
        submission.setRequestedBy("developer"); submission.setWorkflowStatus(WorkflowStatus.AWAITING_APPROVAL);
        submission.setVerdict(Events.Verdict.PASS);
        when(submissions.lockById(1L)).thenReturn(Optional.of(submission));
        when(approvals.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    @Test void approvalAndRejection() {
        service.review(1L,ApprovalService.Decision.APPROVE,"Reviewed");
        assertEquals(WorkflowStatus.AUTHORIZED,submission.getWorkflowStatus());
        assertEquals(409,assertThrows(ResponseStatusException.class,()->service.review(1L,ApprovalService.Decision.APPROVE,"Again")).getStatusCode().value());
        submission.setWorkflowStatus(WorkflowStatus.AWAITING_APPROVAL);
        service.review(1L,ApprovalService.Decision.REJECT,"Needs correction");
        assertEquals(WorkflowStatus.REJECTED,submission.getWorkflowStatus());
    }
    @Test void selfAndBlockedCannotAuthorize() {
        submission.setRequestedBy("reviewer");
        assertEquals(403,assertThrows(ResponseStatusException.class,()->service.review(1L,ApprovalService.Decision.APPROVE,"Self")).getStatusCode().value());
        submission.setRequestedBy("developer"); submission.setVerdict(Events.Verdict.FAIL);
        assertEquals(409,assertThrows(ResponseStatusException.class,()->service.review(1L,ApprovalService.Decision.APPROVE,"No")).getStatusCode().value());
        verifyNoInteractions(approvals);
    }
}
