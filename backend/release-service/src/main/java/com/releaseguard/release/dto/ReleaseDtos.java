package com.releaseguard.release.dto;

import com.releaseguard.release.model.*;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.*;
import java.math.BigDecimal;
public final class ReleaseDtos {
    private ReleaseDtos() {}
    public record ReleaseInput(@NotNull Long applicationId,@NotBlank String versionLabel,
        @NotBlank @Pattern(regexp="[0-9a-fA-F]{40}") String commitSha) {}
    public record ReleaseView(Long id,Long applicationId,String versionLabel,String commitSha,String createdBy,Instant createdAt) {}
    public record ReportInput(@NotNull ReportType reportType,@NotBlank String pipelineRunId,@NotBlank String commitSha,
        @NotNull Instant producedAt,@NotNull Map<String,Object> data,String artifactDigest) {}
    public record BundleInput(@NotBlank String pipelineProvider,@NotBlank String pipelineRunId,@NotBlank String commitSha,
        @NotEmpty List<@Valid ReportInput> reports) {}
    public record ReportView(ReportType reportType,String pipelineRunId,String commitSha,Instant producedAt,
        Map<String,Object> data,String artifactDigest) {}
    public record BundleView(Long id,Long releaseId,String pipelineProvider,String pipelineRunId,String commitSha,
        String source,Instant submittedAt,List<ReportView> reports) {}
    public record SubmissionInput(@NotNull Long environmentId,@NotNull Long evidenceBundleId) {}
    public record SubmissionView(Long id,Long releaseId,Long bundleId,Long environmentId,Long policyId,
        String requestedBy,Instant requestedAt,WorkflowStatus workflowStatus) {}
}
