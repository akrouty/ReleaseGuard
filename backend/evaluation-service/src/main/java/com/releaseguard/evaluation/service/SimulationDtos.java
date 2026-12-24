package com.releaseguard.evaluation.service;

import com.releaseguard.evaluation.engine.DecisionEngine.Result;
import com.releaseguard.events.Events.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class SimulationDtos {
    private SimulationDtos() {}
    public record Input(@NotNull @Positive Long applicationId,@NotNull @Positive Long environmentId,
        @NotNull @Positive Long baselinePolicyVersionId,@NotNull @Positive Long candidatePolicyVersionId,
        @NotNull Instant periodFrom,@NotNull Instant periodTo,@Min(1) @Max(500) Integer limit) {}
    public record Statistics(Map<Verdict,Integer> baselineCounts,Map<Verdict,Integer> candidateCounts,
        Map<String,Integer> baselineBlockingRules,Map<String,Integer> candidateBlockingRules) {}
    public record Run(Long id,Long applicationId,Long environmentId,Policy baseline,Policy candidate,
        Instant periodFrom,Instant periodTo,Instant createdAt,String requestedBy,int sampleLimit,
        long matchingCount,int sampleSize,boolean truncated,int passToNonPass,int nonPassToPass,
        int changedVerdicts,int distinctReleases,int impactedReleases,Statistics statistics) {}
    public record Item(Long id,Long historicalEvaluationId,Long submissionId,Long releaseId,
        Instant requestedAt,Verdict historicalVerdict,Verdict baselineVerdict,Verdict candidateVerdict,
        String transition,List<Result> baselineResults,List<Result> candidateResults) {}
}
