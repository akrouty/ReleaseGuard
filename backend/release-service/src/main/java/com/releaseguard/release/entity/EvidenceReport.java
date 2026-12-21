package com.releaseguard.release.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.release.model.*;

@Entity
@Table(name="reports", uniqueConstraints=@UniqueConstraint(columnNames={"bundle_id","report_type"}))
public class EvidenceReport {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="bundle_id", nullable=false)
    private EvidenceBundle bundle;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private ReportType reportType;
    @Column(nullable=false)
    private String pipelineRunId;
    @Column(nullable=false)
    private String commitSha;
    @Column(nullable=false)
    private Instant producedAt;
    @Column(nullable=false, columnDefinition="text")
    private String dataJson;

    private String artifactDigest;
    public Long getId() { return id; }
    public EvidenceBundle getBundle() { return bundle; }
    public void setBundle(EvidenceBundle value) { this.bundle = value; }
    public ReportType getReportType() { return reportType; }
    public void setReportType(ReportType value) { this.reportType = value; }
    public String getPipelineRunId() { return pipelineRunId; }
    public void setPipelineRunId(String value) { this.pipelineRunId = value; }
    public String getCommitSha() { return commitSha; }
    public void setCommitSha(String value) { this.commitSha = value; }
    public Instant getProducedAt() { return producedAt; }
    public void setProducedAt(Instant value) { this.producedAt = value; }
    public String getDataJson() { return dataJson; }
    public void setDataJson(String value) { this.dataJson = value; }
    public String getArtifactDigest() { return artifactDigest; }
    public void setArtifactDigest(String value) { this.artifactDigest = value; }
}
