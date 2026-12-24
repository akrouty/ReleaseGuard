package com.releaseguard.evaluation.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="simulation_runs")
public class SimulationRun {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false) private Long applicationId;
    @Column(nullable=false) private Long environmentId;
    @Column(nullable=false) private Long baselinePolicyVersionId;
    @Column(nullable=false) private Long candidatePolicyVersionId;
    @Column(nullable=false,columnDefinition="datetime(6)") private Instant periodFrom;
    @Column(nullable=false,columnDefinition="datetime(6)") private Instant periodTo;
    @Column(nullable=false) private Instant createdAt;
    @Column(nullable=false,length=255) private String requestedBy;
    @Column(nullable=false) private int sampleLimit;
    @Column(nullable=false) private long matchingCount;
    @Column(nullable=false) private int sampleSize;
    @Column(nullable=false) private boolean truncated;
    @Column(nullable=false) private int passToNonPass;
    @Column(nullable=false) private int nonPassToPass;
    @Column(nullable=false) private int changedVerdicts;
    @Column(nullable=false) private int distinctReleases;
    @Column(nullable=false) private int impactedReleases;
    @Column(nullable=false,columnDefinition="longtext") private String baselineSnapshot;
    @Column(nullable=false,columnDefinition="longtext") private String candidateSnapshot;
    @Column(nullable=false,columnDefinition="longtext") private String statistics;
    @OneToMany(mappedBy="run",cascade=CascadeType.ALL)
    private List<SimulationItem> items=new ArrayList<>();

    protected SimulationRun() {}
    public SimulationRun(Long app,Long env,Long baseline,Long candidate,Instant from,Instant to,String user,
                         int limit,long matching,String baselineJson,String candidateJson) {
        applicationId=app; environmentId=env; baselinePolicyVersionId=baseline; candidatePolicyVersionId=candidate;
        periodFrom=from; periodTo=to; requestedBy=user; createdAt=Instant.now(); sampleLimit=limit;
        matchingCount=matching; baselineSnapshot=baselineJson; candidateSnapshot=candidateJson;
    }
    public void add(SimulationItem item) { items.add(item); }
    public void summarize(int sampleSize,boolean truncated,int down,int up,int changed,int releases,int impacted,String json) {
        this.sampleSize=sampleSize; this.truncated=truncated; passToNonPass=down; nonPassToPass=up;
        changedVerdicts=changed; distinctReleases=releases; impactedReleases=impacted; statistics=json;
    }
    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public Long getEnvironmentId() { return environmentId; }
    public Long getBaselinePolicyVersionId() { return baselinePolicyVersionId; }
    public Long getCandidatePolicyVersionId() { return candidatePolicyVersionId; }
    public Instant getPeriodFrom() { return periodFrom; }
    public Instant getPeriodTo() { return periodTo; }
    public Instant getCreatedAt() { return createdAt; }
    public String getRequestedBy() { return requestedBy; }
    public int getSampleLimit() { return sampleLimit; }
    public long getMatchingCount() { return matchingCount; }
    public int getSampleSize() { return sampleSize; }
    public boolean isTruncated() { return truncated; }
    public int getPassToNonPass() { return passToNonPass; }
    public int getNonPassToPass() { return nonPassToPass; }
    public int getChangedVerdicts() { return changedVerdicts; }
    public int getDistinctReleases() { return distinctReleases; }
    public int getImpactedReleases() { return impactedReleases; }
    public String getBaselineSnapshot() { return baselineSnapshot; }
    public String getCandidateSnapshot() { return candidateSnapshot; }
    public String getStatistics() { return statistics; }
}
