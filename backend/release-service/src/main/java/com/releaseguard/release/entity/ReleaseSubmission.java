package com.releaseguard.release.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.release.model.*;

@Entity
@Table(name="submissions", uniqueConstraints=@UniqueConstraint(columnNames={"release_id","bundle_id","environment_id","policy_id"}))
public class ReleaseSubmission {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="release_id", nullable=false)
    private Release release;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="bundle_id", nullable=false)
    private EvidenceBundle bundle;
    @Column(nullable=false)
    private Long environmentId;
    @Column(nullable=false)
    private Long policyId;
    @Column(nullable=false, columnDefinition="text")
    private String policySnapshot;
    @Column(nullable=false)
    private String requestedBy;
    @Column(nullable=false)
    private Instant requestedAt;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private WorkflowStatus workflowStatus;
    public Long getId() { return id; }
    public Release getRelease() { return release; }
    public void setRelease(Release value) { this.release = value; }
    public EvidenceBundle getBundle() { return bundle; }
    public void setBundle(EvidenceBundle value) { this.bundle = value; }
    public Long getEnvironmentId() { return environmentId; }
    public void setEnvironmentId(Long value) { this.environmentId = value; }
    public Long getPolicyId() { return policyId; }
    public void setPolicyId(Long value) { this.policyId = value; }
    public String getPolicySnapshot() { return policySnapshot; }
    public void setPolicySnapshot(String value) { this.policySnapshot = value; }
    public String getRequestedBy() { return requestedBy; }
    public void setRequestedBy(String value) { this.requestedBy = value; }
    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant value) { this.requestedAt = value; }
    public WorkflowStatus getWorkflowStatus() { return workflowStatus; }
    public void setWorkflowStatus(WorkflowStatus value) { this.workflowStatus = value; }
}
