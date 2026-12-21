package com.releaseguard.release.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.release.model.*;

@Entity
@Table(name="releases", uniqueConstraints=@UniqueConstraint(columnNames={"application_id","version_label"}))
public class Release {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(nullable=false)
    private Long applicationId;
    @Column(nullable=false)
    private String versionLabel;
    @Column(nullable=false)
    private String commitSha;
    @Column(nullable=false)
    private String createdBy;
    @Column(nullable=false)
    private Instant createdAt;
    public Long getId() { return id; }
    public Long getApplicationId() { return applicationId; }
    public void setApplicationId(Long value) { this.applicationId = value; }
    public String getVersionLabel() { return versionLabel; }
    public void setVersionLabel(String value) { this.versionLabel = value; }
    public String getCommitSha() { return commitSha; }
    public void setCommitSha(String value) { this.commitSha = value; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String value) { this.createdBy = value; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant value) { this.createdAt = value; }
}
