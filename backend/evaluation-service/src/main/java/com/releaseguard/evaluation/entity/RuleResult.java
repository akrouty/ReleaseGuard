package com.releaseguard.evaluation.entity;
import jakarta.persistence.*;
import com.releaseguard.events.Events.RuleStatus;
import java.math.BigDecimal;
@Entity @Table(name="rule_results")
public class RuleResult {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="evaluation_id",nullable=false)
    private Evaluation evaluation;
    @Column(nullable=false,length=64) private String metric;
    @Column(nullable=false,length=16) private String operator;
    @Column(precision=24,scale=8) private BigDecimal expectedValue;
    @Column(precision=24,scale=8) private BigDecimal observedValue;
    @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private RuleStatus status;
    @Column(nullable=false,length=512) private String reason;
    @Column(length=512) private String recommendation;
    protected RuleResult() {}
    public RuleResult(Evaluation evaluation,com.releaseguard.evaluation.engine.DecisionEngine.Result r) {
        this.evaluation=evaluation; metric=r.metric(); operator=r.operator(); expectedValue=r.expected();
        observedValue=r.observed(); status=r.status(); reason=r.reason(); recommendation=r.recommendation();
    }
    public String getMetric() { return metric; }
    public String getOperator() { return operator; }
    public BigDecimal getExpectedValue() { return expectedValue; }
    public BigDecimal getObservedValue() { return observedValue; }
    public RuleStatus getStatus() { return status; }
    public String getReason() { return reason; }
    public String getRecommendation() { return recommendation; }
}
