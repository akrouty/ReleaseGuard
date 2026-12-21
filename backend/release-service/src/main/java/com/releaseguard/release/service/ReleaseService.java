package com.releaseguard.release.service;

import com.releaseguard.release.entity.*;
import com.releaseguard.release.repository.*;
import com.releaseguard.release.model.*;
import com.releaseguard.release.dto.ReleaseDtos.*;
import com.releaseguard.release.client.ApplicationClient;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.core.type.TypeReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.*;
import feign.FeignException;
import com.releaseguard.events.Events;
import com.releaseguard.release.entity.OutboxMessage;
import com.releaseguard.release.repository.OutboxRepository;
import java.time.Instant;
import java.util.*;
import java.math.BigDecimal;
@Service
@Transactional
public class ReleaseService {
    private final ReleaseRepository releases;
    private final EvidenceBundleRepository bundles;
    private final ReleaseSubmissionRepository submissions;
    private final ApplicationClient applications;
    private final ObjectMapper json;
    private final OutboxRepository outbox;
    public ReleaseService(ReleaseRepository releases,EvidenceBundleRepository bundles,
        ReleaseSubmissionRepository submissions,ApplicationClient applications,ObjectMapper json,OutboxRepository outbox) {
        this.releases=releases; this.bundles=bundles; this.submissions=submissions;
        this.applications=applications; this.json=json; this.outbox=outbox;
    }
    private ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND,"Resource not found"); }
    private ResponseStatusException invalid(String why) { return new ResponseStatusException(HttpStatus.BAD_REQUEST,why); }
    private Release release(Long id) { return releases.findById(id).orElseThrow(this::missing); }
    private ReleaseView view(Release r) {
        return new ReleaseView(r.getId(),r.getApplicationId(),r.getVersionLabel(),r.getCommitSha(),r.getCreatedBy(),r.getCreatedAt());
    }
    public ReleaseView create(ReleaseInput in) {
        try {
            if(!applications.application(in.applicationId()).active()) throw invalid("Application inactive");
        } catch(FeignException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Application service unavailable"); }
        Release r=new Release(); r.setApplicationId(in.applicationId()); r.setVersionLabel(in.versionLabel());
        r.setCommitSha(in.commitSha()); r.setCreatedBy(com.releaseguard.security.CurrentUser.subject()); r.setCreatedAt(Instant.now());
        return view(releases.save(r));
    }
    @Transactional(readOnly=true)
    public ReleaseView get(Long id) { return view(release(id)); }
    @Transactional(readOnly=true)
    public Page<ReleaseView> list(Pageable page) { return releases.findAll(page).map(this::view); }
    private String encode(Object value) { return json.writeValueAsString(value); }
    private Map<String,Object> decode(String value) { return json.readValue(value,new TypeReference<Map<String,Object>>() {}); }
    private void number(Map<String,Object> data,String key,boolean percent) {
        Object raw=data.get(key);
        if(!(raw instanceof Number)) throw invalid("Invalid numeric field: "+key);
        BigDecimal n;
        try { n=new BigDecimal(raw.toString()); } catch(NumberFormatException e) { throw invalid("Invalid number"); }
        if(n.signum()<0 || (percent ? n.compareTo(BigDecimal.valueOf(100))>0 : n.stripTrailingZeros().scale()>0))
            throw invalid("Number outside allowed range: "+key);
    }
    private void validate(ReportInput r) {
        Map<String,Object> d=r.data();
        Set<String> allowed=switch(r.reportType()) {
            case BUILD -> Set.of("success");
            case DEPENDENCY_SCAN -> Set.of("completed");
            case CODE_QUALITY -> Set.of("coveragePercent");
            case SECURITY_SCAN -> Set.of("criticalCount","highCount");
            case UNIT_TESTS -> Set.of("total","passed");
        };
        if(!d.keySet().equals(allowed)) throw invalid("Unexpected or missing report fields");
        switch(r.reportType()) {
            case BUILD -> { if(!(d.get("success") instanceof Boolean)) throw invalid("Boolean success required"); }
            case DEPENDENCY_SCAN -> { if(!(d.get("completed") instanceof Boolean)) throw invalid("Boolean completed required"); }
            case CODE_QUALITY -> number(d,"coveragePercent",true);
            case SECURITY_SCAN -> { number(d,"criticalCount",false); number(d,"highCount",false); }
            case UNIT_TESTS -> {
                number(d,"total",false); number(d,"passed",false);
                BigDecimal total=new BigDecimal(d.get("total").toString()), passed=new BigDecimal(d.get("passed").toString());
                if(total.signum()==0 || passed.compareTo(total)>0) throw invalid("Invalid test counts");
            }
        }
    }
    public BundleView importBundle(Long id,BundleInput in) {
        Release r=release(id); Instant now=Instant.now();
        if(!r.getCommitSha().equals(in.commitSha())) throw invalid("Bundle commit differs from release");
        Set<ReportType> types=EnumSet.noneOf(ReportType.class);
        for(ReportInput report:in.reports()) {
            if(!types.add(report.reportType()) || !in.pipelineRunId().equals(report.pipelineRunId()) ||
               !in.commitSha().equals(report.commitSha()) || report.producedAt().isAfter(now))
                throw invalid("Duplicate report or inconsistent provenance/date");
            validate(report);
        }
        EvidenceBundle b=new EvidenceBundle(); b.setRelease(r); b.setPipelineProvider(in.pipelineProvider());
        b.setPipelineRunId(in.pipelineRunId()); b.setCommitSha(in.commitSha()); b.setSource("API"); b.setSubmittedAt(now);
        b.setReports(new ArrayList<>());
        for(ReportInput report:in.reports()) {
            EvidenceReport e=new EvidenceReport(); e.setBundle(b); e.setReportType(report.reportType());
            e.setPipelineRunId(report.pipelineRunId()); e.setCommitSha(report.commitSha()); e.setProducedAt(report.producedAt());
            e.setDataJson(encode(report.data())); e.setArtifactDigest(report.artifactDigest()); b.getReports().add(e);
        }
        return view(bundles.save(b));
    }
    private BundleView view(EvidenceBundle b) {
        return new BundleView(b.getId(),b.getRelease().getId(),b.getPipelineProvider(),b.getPipelineRunId(),
            b.getCommitSha(),b.getSource(),b.getSubmittedAt(),b.getReports().stream().map(e ->
                new ReportView(e.getReportType(),e.getPipelineRunId(),e.getCommitSha(),e.getProducedAt(),
                    decode(e.getDataJson()),e.getArtifactDigest())).toList());
    }
    @Transactional(readOnly=true)
    public BundleView bundle(Long id) { return view(bundles.detail(id).orElseThrow(this::missing)); }
    @Transactional(readOnly=true)
    public List<BundleView> bundles(Long id) { release(id); return bundles.findByReleaseId(id).stream().map(this::view).toList(); }
    public SubmissionView submit(Long id,SubmissionInput in) {
        Release r=release(id);
        EvidenceBundle b=bundles.findById(in.evidenceBundleId()).orElseThrow(this::missing);
        if(!b.getRelease().getId().equals(id)) throw invalid("Bundle belongs to another release");
        ApplicationClient.Resolution resolved;
        try { resolved=applications.resolve(in.environmentId()); }
        catch(FeignException e) { throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Application service unavailable"); }
        if(!r.getApplicationId().equals(resolved.application().id()) || !resolved.application().active() ||
            !resolved.environment().active() || !resolved.environment().id().equals(in.environmentId()) ||
            !resolved.policy().environmentId().equals(in.environmentId()) || !"ACTIVE".equals(resolved.policy().status()))
            throw invalid("Policy does not match release environment");
        ReleaseSubmission s=new ReleaseSubmission(); s.setRelease(r); s.setBundle(b); s.setEnvironmentId(in.environmentId());
        s.setPolicyId(resolved.policy().id()); s.setPolicySnapshot(encode(resolved.policy()));
        s.setRequestedBy(com.releaseguard.security.CurrentUser.subject()); s.setRequestedAt(Instant.now()); s.setWorkflowStatus(WorkflowStatus.PENDING);
        s.setManualApprovalRequired(resolved.policy().manualApprovalRequired());
        String eventId=UUID.randomUUID().toString();
        s.setRequestEventId(eventId);
        s=submissions.save(s);
        var policy=resolved.policy();
        var snapshot=new Events.Policy(policy.id(),policy.environmentId(),policy.version(),policy.status(),
            policy.manualApprovalRequired(),policy.maxReportAgeHours(),policy.rules().stream()
                .map(rule -> new Events.Rule(rule.metric(),rule.operator(),rule.thresholdValue())).toList());
        // Only normalized fields enter the event. The outbox and submission commit together.
        var evidence=new Events.Evidence(b.getId(),b.getPipelineRunId(),b.getCommitSha(),
            b.getReports().stream().map(report -> new Events.Report(report.getReportType().name(),
                report.getPipelineRunId(),report.getCommitSha(),report.getProducedAt(),decode(report.getDataJson()))).toList());
        var event=new Events.Request(eventId,1,Instant.now(),eventId,"EvaluationRequested",s.getId(),r.getId(),
            r.getApplicationId(),in.environmentId(),r.getCommitSha(),s.getRequestedAt(),snapshot,evidence);
        outbox.save(new OutboxMessage(eventId,Events.REQUESTED,encode(event)));
        return view(s);
    }
    private SubmissionView view(ReleaseSubmission s) {
        return new SubmissionView(s.getId(),s.getRelease().getId(),s.getBundle().getId(),s.getEnvironmentId(),
            s.getPolicyId(),s.getRequestedBy(),s.getRequestedAt(),s.getWorkflowStatus(),s.getEvaluationId(),s.getVerdict());
    }
    @Transactional(readOnly=true)
    public SubmissionView submission(Long id) { return view(submissions.findById(id).orElseThrow(this::missing)); }
    @Transactional(readOnly=true)
    public Page<SubmissionView> submissions(Pageable page) { return submissions.findAll(page).map(this::view); }
}
