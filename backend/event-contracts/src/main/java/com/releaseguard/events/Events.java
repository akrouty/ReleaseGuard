package com.releaseguard.events;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
// Wire contracts only. Services own their persistence and never share JPA entities.
public final class Events {
    private Events() {}
    public static final String EXCHANGE="releaseguard.events";
    public static final String REQUESTED="release.evaluation.requested.v1";
    public static final String COMPLETED="release.evaluation.completed.v1";
    public enum Verdict { PASS, FAIL, INCOMPLETE, INVALID_EVIDENCE }
    public enum RuleStatus { PASS, FAIL, MISSING, INVALID }
    public record Rule(String metric,String operator,BigDecimal thresholdValue) {}
    public record Policy(Long id,Long environmentId,int version,String status,boolean manualApprovalRequired,
                         Integer maxReportAgeHours,List<Rule> rules) {}
    public record Report(String reportType,String pipelineRunId,String commitSha,Instant producedAt,Map<String,Object> data) {}
    public record Evidence(Long bundleId,String pipelineRunId,String commitSha,List<Report> reports) {}
    public record Request(String eventId,int schemaVersion,Instant occurredAt,String correlationId,String type,
        Long submissionId,Long releaseId,Long applicationId,Long environmentId,String commitSha,
        Instant requestedAt,Policy policy,Evidence evidence) {}
    public record Completed(String eventId,int schemaVersion,Instant occurredAt,String correlationId,String type,
        Long submissionId,Long evaluationId,Long policyVersionId,Verdict verdict,boolean manualApprovalRequired) {}
}
