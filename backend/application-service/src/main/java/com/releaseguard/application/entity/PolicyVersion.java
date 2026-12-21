package com.releaseguard.application.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.application.model.*;

@Entity
@Table(name="policies", uniqueConstraints=@UniqueConstraint(columnNames={"environment_id","version"}))
public class PolicyVersion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="environment_id", nullable=false)
    private DeploymentEnvironment environment;
    @Column(nullable=false)
    private int version;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private PolicyStatus status;
    @Column(nullable=false)
    private boolean manualApprovalRequired;

    private Integer maxReportAgeHours;
    @Column(nullable=false)
    private String createdBy;
    @Column(nullable=false)
    private Instant createdAt;

    private Instant activatedAt;
    @OneToMany(mappedBy="policy", cascade=CascadeType.ALL, orphanRemoval=true)
    private List<PolicyRule> rules;
    public Long getId() { return id; }
    public DeploymentEnvironment getEnvironment() { return environment; }
    public void setEnvironment(DeploymentEnvironment value) { this.environment = value; }
    public int getVersion() { return version; }
    public void setVersion(int value) { this.version = value; }
    public PolicyStatus getStatus() { return status; }
    public void setStatus(PolicyStatus value) { this.status = value; }
    public boolean isManualApprovalRequired() { return manualApprovalRequired; }
    public void setManualApprovalRequired(boolean value) { this.manualApprovalRequired = value; }
    public Integer getMaxReportAgeHours() { return maxReportAgeHours; }
    public void setMaxReportAgeHours(Integer value) { this.maxReportAgeHours = value; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String value) { this.createdBy = value; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant value) { this.createdAt = value; }
    public Instant getActivatedAt() { return activatedAt; }
    public void setActivatedAt(Instant value) { this.activatedAt = value; }
    public List<PolicyRule> getRules() { return rules; }
    public void setRules(List<PolicyRule> value) { this.rules = value; }
}
