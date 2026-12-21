package com.releaseguard.application.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
import com.releaseguard.application.model.*;

@Entity
@Table(name="rules", uniqueConstraints=@UniqueConstraint(columnNames={"policy_id","metric"}))
public class PolicyRule {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="policy_id", nullable=false)
    private PolicyVersion policy;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private Metric metric;
    @Enumerated(EnumType.STRING) @Column(nullable=false)
    private RuleOperator operator;
    @Column(nullable=false, precision=12, scale=4)
    private BigDecimal thresholdValue;
    public Long getId() { return id; }
    public PolicyVersion getPolicy() { return policy; }
    public void setPolicy(PolicyVersion value) { this.policy = value; }
    public Metric getMetric() { return metric; }
    public void setMetric(Metric value) { this.metric = value; }
    public RuleOperator getOperator() { return operator; }
    public void setOperator(RuleOperator value) { this.operator = value; }
    public BigDecimal getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(BigDecimal value) { this.thresholdValue = value; }
}
