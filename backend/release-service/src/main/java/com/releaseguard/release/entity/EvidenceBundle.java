package com.releaseguard.release.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.release.model.*;

@Entity
@Table(name="bundles")
public class EvidenceBundle {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="release_id", nullable=false)
    private Release release;
    @Column(nullable=false)
    private String pipelineProvider;
    @Column(nullable=false)
    private String pipelineRunId;
    @Column(nullable=false)
    private String commitSha;
    @Column(nullable=false)
    private String source;
    @Column(nullable=false)
    private Instant submittedAt;
    @OneToMany(mappedBy="bundle", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<EvidenceReport> reports;
    public Long getId() { return id; }
    public Release getRelease() { return release; }
    public void setRelease(Release value) { this.release = value; }
    public String getPipelineProvider() { return pipelineProvider; }
    public void setPipelineProvider(String value) { this.pipelineProvider = value; }
    public String getPipelineRunId() { return pipelineRunId; }
    public void setPipelineRunId(String value) { this.pipelineRunId = value; }
    public String getCommitSha() { return commitSha; }
    public void setCommitSha(String value) { this.commitSha = value; }
    public String getSource() { return source; }
    public void setSource(String value) { this.source = value; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant value) { this.submittedAt = value; }
    public List<EvidenceReport> getReports() { return reports; }
    public void setReports(List<EvidenceReport> value) { this.reports = value; }
}
