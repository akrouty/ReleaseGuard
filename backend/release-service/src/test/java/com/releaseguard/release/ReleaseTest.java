package com.releaseguard.release;
import com.releaseguard.release.service.ReleaseService;
import com.releaseguard.release.client.ApplicationClient;
import com.releaseguard.release.dto.ReleaseDtos.*;
import com.releaseguard.release.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.NONE)
class ReleaseTest {
    @org.junit.jupiter.api.BeforeEach void authenticate() {
        var jwt=org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test")
            .header("alg","RS256").subject("test-subject").build();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(jwt,java.util.List.of()));
    }
    @org.junit.jupiter.api.AfterEach void clearIdentity() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Autowired ReleaseService service;
    @MockitoBean ApplicationClient client;
    String sha="0123456789abcdef0123456789abcdef01234567";
    @Test void rejectsInconsistentEvidenceAndKeepsSubmissionPending() {
        when(client.application(1L)).thenReturn(new ApplicationClient.ApplicationInfo(1L,true));
        when(client.resolve(2L)).thenReturn(new ApplicationClient.Resolution(
            new ApplicationClient.ApplicationInfo(1L,true),new ApplicationClient.EnvironmentInfo(2L,1L,true),
            new ApplicationClient.Policy(3L,2L,1,"ACTIVE",true,null,List.of())));
        var r=service.create(new ReleaseInput(1L,"1.0",sha));
        var bad=new ReportInput(ReportType.BUILD,"other",sha,Instant.now(),Map.of("success",true),null);
        assertThrows(ResponseStatusException.class,()->service.importBundle(r.id(),new BundleInput("DEMO","run",sha,List.of(bad))));
        var good=new ReportInput(ReportType.BUILD,"run",sha,Instant.now(),Map.of("success",true),null);
        var b=service.importBundle(r.id(),new BundleInput("DEMO","run",sha,List.of(good)));
        var s=service.submit(r.id(),new SubmissionInput(2L,b.id()));
        assertEquals(WorkflowStatus.PENDING,s.workflowStatus());
        assertEquals(3L,s.policyId());
    }
}
