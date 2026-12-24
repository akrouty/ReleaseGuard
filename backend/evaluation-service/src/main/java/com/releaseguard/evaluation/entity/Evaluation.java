package com.releaseguard.evaluation.entity;
import jakarta.persistence.*;
import com.releaseguard.events.Events.Verdict;
import java.time.Instant;
import java.util.*;
@Entity @Table(name="evaluations")
public class Evaluation {
    @Column(length=64) private String requestFingerprint;
    public String getRequestFingerprint() { return requestFingerprint; }
    public void setRequestFingerprint(String value) { requestFingerprint=value; }
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(nullable=false,unique=true) private Long submissionId;
    @Column(nullable=false) private Long releaseId;
    @Column(nullable=false) private Long applicationId;
    @Column(nullable=false) private Long environmentId;
    @Column(nullable=false) private Long policyVersionId;
    @Column(nullable=false,length=40) private String commitSha;
    @Column(nullable=false) private Instant requestedAt;
    @Column(nullable=false) private Instant evaluatedAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=32) private Verdict verdict;
    @Column(nullable=false,columnDefinition="longtext") private String evidenceSnapshot;
    @Column(nullable=false,columnDefinition="longtext") private String policySnapshot;
    @OneToMany(mappedBy="evaluation",cascade=CascadeType.ALL,orphanRemoval=true)
    private List<RuleResult> results=new ArrayList<>();
    protected Evaluation() {}
    public Evaluation(Long submissionId,Long releaseId,Long applicationId,Long environmentId,Long policyVersionId,
                      String commitSha,Instant requestedAt,Verdict verdict,String evidenceSnapshot,String policySnapshot) {
        this.submissionId=submissionId; this.releaseId=releaseId; this.applicationId=applicationId;
        this.environmentId=environmentId; this.policyVersionId=policyVersionId; this.commitSha=commitSha;
        this.requestedAt=requestedAt; this.evaluatedAt=Instant.now(); this.verdict=verdict;
        this.evidenceSnapshot=evidenceSnapshot; this.policySnapshot=policySnapshot;
    }
    public void add(RuleResult result) { results.add(result); }
    public Long getId() { return id; }
    public Long getSubmissionId() { return submissionId; }
    public Long getReleaseId() { return releaseId; }
    public Long getApplicationId() { return applicationId; }
    public Long getEnvironmentId() { return environmentId; }
    public Long getPolicyVersionId() { return policyVersionId; }
    public String getCommitSha() { return commitSha; }
    public Instant getRequestedAt() { return requestedAt; }
    public Instant getEvaluatedAt() { return evaluatedAt; }
    public Verdict getVerdict() { return verdict; }
    public String getEvidenceSnapshot() { return evidenceSnapshot; }
    public String getPolicySnapshot() { return policySnapshot; }
    public List<RuleResult> getResults() { return results; }
}
