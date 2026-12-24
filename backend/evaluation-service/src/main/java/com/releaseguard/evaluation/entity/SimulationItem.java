package com.releaseguard.evaluation.entity;

import com.releaseguard.events.Events.Verdict;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="simulation_items")
public class SimulationItem {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="run_id",nullable=false) private SimulationRun run;
    @Column(nullable=false) private Long historicalEvaluationId;
    @Column(nullable=false) private Long submissionId;
    @Column(nullable=false) private Long releaseId;
    @Column(nullable=false) private Instant requestedAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private Verdict historicalVerdict;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private Verdict baselineVerdict;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private Verdict candidateVerdict;
    @Column(nullable=false,length=32) private String transition;
    @Column(nullable=false,columnDefinition="longtext") private String baselineResults;
    @Column(nullable=false,columnDefinition="longtext") private String candidateResults;
    protected SimulationItem() {}
    public SimulationItem(SimulationRun run,Evaluation historical,Verdict baseline,Verdict candidate,String transition,
                          String baselineResults,String candidateResults) {
        this.run=run; historicalEvaluationId=historical.getId(); submissionId=historical.getSubmissionId();
        releaseId=historical.getReleaseId(); requestedAt=historical.getRequestedAt();
        historicalVerdict=historical.getVerdict(); baselineVerdict=baseline; candidateVerdict=candidate;
        this.transition=transition; this.baselineResults=baselineResults; this.candidateResults=candidateResults;
    }
    public Long getId() { return id; }
    public Long getHistoricalEvaluationId() { return historicalEvaluationId; }
    public Long getSubmissionId() { return submissionId; }
    public Long getReleaseId() { return releaseId; }
    public Instant getRequestedAt() { return requestedAt; }
    public Verdict getHistoricalVerdict() { return historicalVerdict; }
    public Verdict getBaselineVerdict() { return baselineVerdict; }
    public Verdict getCandidateVerdict() { return candidateVerdict; }
    public String getTransition() { return transition; }
    public String getBaselineResults() { return baselineResults; }
    public String getCandidateResults() { return candidateResults; }
}
