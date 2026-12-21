package com.releaseguard.release.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name="approvals")
public class Approval {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="submission_id",nullable=false,unique=true) private Long submissionId;
    @Column(nullable=false,length=16) private String decision;
    @Column(name="reviewed_by",nullable=false) private String reviewedBy;
    @Column(name="reviewed_at",nullable=false) private Instant reviewedAt;
    @Column(nullable=false,length=1000) private String comment;
    protected Approval() {}
    public Approval(Long submissionId,String decision,String reviewedBy,Instant reviewedAt,String comment) {
        this.submissionId=submissionId; this.decision=decision; this.reviewedBy=reviewedBy;
        this.reviewedAt=reviewedAt; this.comment=comment;
    }
    public Long getId() { return id; }
    public Long getSubmissionId() { return submissionId; }
    public String getDecision() { return decision; }
    public String getReviewedBy() { return reviewedBy; }
    public Instant getReviewedAt() { return reviewedAt; }
    public String getComment() { return comment; }
}
