package com.releaseguard.evaluation;

import com.releaseguard.evaluation.client.CatalogClient;
import com.releaseguard.evaluation.engine.DecisionEngine;
import com.releaseguard.evaluation.entity.*;
import com.releaseguard.evaluation.repository.*;
import com.releaseguard.evaluation.service.*;
import com.releaseguard.evaluation.service.SimulationDtos.Input;
import com.releaseguard.events.Events.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.data.domain.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SimulationServiceTest {
    final CatalogClient catalog=mock(CatalogClient.class);
    final EvaluationRepository history=mock(EvaluationRepository.class);
    final SimulationRepository runs=mock(SimulationRepository.class);
    final SimulationItemRepository items=mock(SimulationItemRepository.class);
    final JsonMapper json=JsonMapper.builder().build();
    final DecisionEngine engine=new DecisionEngine();
    final SimulationService service=new SimulationService(catalog,history,runs,items,engine,json);
    final Instant date=Instant.parse("2020-01-02T12:00:00Z");
    final String sha="0123456789abcdef0123456789abcdef01234567";
    Input input() { return new Input(1L,2L,3L,4L,date.minusSeconds(86400),date.plusSeconds(86400),1); }
    CatalogClient.Policy policy(long id,String status,int threshold) {
        return new CatalogClient.Policy(id,2L,1,status,true,2,
            List.of(new CatalogClient.Rule("CODE_COVERAGE","GTE",BigDecimal.valueOf(threshold))));
    }
    @BeforeEach void setup() {
        var jwt=Jwt.withTokenValue("test").header("alg","RS256").subject("reviewer").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt,List.of()));
        when(catalog.application(1L)).thenReturn(new CatalogClient.Application(1L));
        when(catalog.environments(1L)).thenReturn(List.of(new CatalogClient.Environment(2L,1L)));
        when(catalog.policy(3L)).thenReturn(policy(3,"ARCHIVED",80));
        when(catalog.policy(4L)).thenReturn(policy(4,"DRAFT",90));
        when(runs.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    @Test void comparesSameHistoricalEvidenceAtOriginalTime() {
        var evidence=new Evidence(5L,"run",sha,List.of(new Report("CODE_QUALITY","run",sha,
            date.minusSeconds(3600),Map.of("coveragePercent",87))));
        var evaluation=mock(Evaluation.class);
        when(evaluation.getId()).thenReturn(6L); when(evaluation.getSubmissionId()).thenReturn(7L);
        when(evaluation.getReleaseId()).thenReturn(8L); when(evaluation.getApplicationId()).thenReturn(1L);
        when(evaluation.getEnvironmentId()).thenReturn(2L); when(evaluation.getCommitSha()).thenReturn(sha);
        when(evaluation.getRequestedAt()).thenReturn(date); when(evaluation.getVerdict()).thenReturn(Verdict.PASS);
        when(evaluation.getEvidenceSnapshot()).thenReturn(json.writeValueAsString(evidence));
        when(history.history(eq(1L),eq(2L),any(),any(),any()))
            .thenReturn(new PageImpl<>(List.of(evaluation),PageRequest.of(0,1),3));
        var run=service.create(input());
        assertEquals(1,run.sampleSize()); assertEquals(3,run.matchingCount()); assertTrue(run.truncated());
        assertEquals(1,run.passToNonPass()); assertEquals(1,run.impactedReleases());
        assertEquals(1,run.statistics().baselineCounts().get(Verdict.PASS));
        assertEquals(1,run.statistics().candidateCounts().get(Verdict.FAIL));
        assertEquals(1,run.statistics().candidateBlockingRules().get("CODE_COVERAGE"));
        verify(evaluation,never()).getPolicySnapshot();
        verify(runs).save(any()); verifyNoMoreInteractions(runs);
    }
    @Test void rejectsOtherScopeAndInvalidPeriodBeforeWriting() {
        when(catalog.policy(4L)).thenReturn(new CatalogClient.Policy(4L,99L,1,"DRAFT",false,null,List.of()));
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.create(input())).getStatusCode().value());
        var bad=new Input(1L,2L,3L,4L,date,date,1);
        assertEquals(400,assertThrows(ResponseStatusException.class,()->service.create(bad)).getStatusCode().value());
        verifyNoInteractions(runs,history);
    }
    @Test void emptySampleHasNoSuccesses() {
        when(history.history(eq(1L),eq(2L),any(),any(),any())).thenReturn(Page.empty());
        var run=service.create(input());
        assertEquals(0,run.sampleSize()); assertFalse(run.truncated());
        assertTrue(run.statistics().baselineCounts().values().stream().allMatch(n -> n==0));
    }
    @Test void realEvaluationStillRequiresActivePolicy() {
        var p=new Policy(4L,2L,1,"DRAFT",false,null,List.of(new Rule("BUILD_SUCCESS","EQ",BigDecimal.ONE)));
        var evidence=new Evidence(5L,"run",sha,List.of(new Report("BUILD","run",sha,date,Map.of("success",true))));
        var request=new Request(null,1,null,null,null,7L,8L,1L,2L,sha,date,p,evidence);
        assertEquals(Verdict.INVALID_EVIDENCE,engine.evaluate(request).verdict());
        assertEquals(Verdict.PASS,engine.evaluateForSimulation(request).verdict());
    }
}
