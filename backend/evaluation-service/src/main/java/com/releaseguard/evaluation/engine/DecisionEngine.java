package com.releaseguard.evaluation.engine;
import com.releaseguard.events.Events.*;
import java.math.*;
import java.time.*;
import java.util.*;
// Pure deterministic evaluation. No clock, database or transport dependencies.
public class DecisionEngine {
    public record Result(String metric,String operator,BigDecimal expected,BigDecimal observed,
                         RuleStatus status,String reason,String recommendation) {}
    public record Decision(Verdict verdict,List<Result> results) {}
    private static final Map<String,String> TYPES=Map.of(
        "TEST_PASS_RATE","UNIT_TESTS","CODE_COVERAGE","CODE_QUALITY",
        "CRITICAL_VULNERABILITIES","SECURITY_SCAN","HIGH_VULNERABILITIES","SECURITY_SCAN",
        "BUILD_SUCCESS","BUILD","DEPENDENCY_SCAN_PRESENT","DEPENDENCY_SCAN");
    private static final Set<String> BOOL=Set.of("BUILD_SUCCESS","DEPENDENCY_SCAN_PRESENT");
    private static final Set<String> PERCENT=Set.of("TEST_PASS_RATE","CODE_COVERAGE");
    private static final BigDecimal HUNDRED=BigDecimal.valueOf(100);
    public Decision evaluate(Request request) { return evaluate(request,false); }
    // Only the simulation entry point accepts unpublished or archived policy snapshots.
    public Decision evaluateForSimulation(Request request) { return evaluate(request,true); }
    private Decision evaluate(Request request,boolean simulation) {
        if(request==null || request.policy()==null || request.policy().rules()==null ||
            request.policy().rules().isEmpty() || request.evidence()==null || request.requestedAt()==null)
            return new Decision(Verdict.INVALID_EVIDENCE,List.of());
        Policy policy=request.policy();
        boolean global=policy.id()==null || !Objects.equals(policy.environmentId(),request.environmentId()) ||
            !( "ACTIVE".equals(policy.status()) || (simulation && ("DRAFT".equals(policy.status()) || "ARCHIVED".equals(policy.status()))) ) || (policy.maxReportAgeHours()!=null && policy.maxReportAgeHours()<=0) ||
            request.evidence().bundleId()==null || request.evidence().pipelineRunId()==null ||
            request.evidence().pipelineRunId().isBlank() || request.commitSha()==null ||
            !request.commitSha().matches("[0-9a-fA-F]{40}") ||
            !Objects.equals(request.commitSha(),request.evidence().commitSha()) || request.evidence().reports()==null;
        Map<String,Report> reports=new HashMap<>();
        if(!global) for(Report r:request.evidence().reports()) {
            if(r==null || r.reportType()==null || !TYPES.containsValue(r.reportType()) ||
                reports.putIfAbsent(r.reportType(),r)!=null ||
                !Objects.equals(r.pipelineRunId(),request.evidence().pipelineRunId()) ||
                !Objects.equals(r.commitSha(),request.commitSha()) || r.producedAt()==null ||
                r.producedAt().isAfter(request.requestedAt())) global=true;
        }
        List<Result> results=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        for(Rule rule:policy.rules()) {
            if(rule==null) { global=true; continue; }
            String metric=rule.metric();
            if(metric==null || !TYPES.containsKey(metric) || !seen.add(metric) || !validRule(rule)) {
                results.add(result(rule,null,RuleStatus.INVALID,"Invalid policy rule","Create a valid policy version"));
                continue;
            }
            if(global) {
                results.add(result(rule,null,RuleStatus.INVALID,"Inconsistent evidence or policy","Provide evidence matching the release and pipeline"));
                continue;
            }
            Report report=reports.get(TYPES.get(metric));
            if(report==null) {
                results.add(result(rule,null,RuleStatus.MISSING,"Required report absent","Run "+TYPES.get(metric)+" and import its report"));
                continue;
            }
            if(policy.maxReportAgeHours()!=null &&
               report.producedAt().isBefore(request.requestedAt().minus(Duration.ofHours(policy.maxReportAgeHours())))) {
                results.add(result(rule,null,RuleStatus.MISSING,"Report expired","Run "+TYPES.get(metric)+" again and import its report"));
                continue;
            }
            BigDecimal observed;
            try { observed=extract(metric,report.data()); }
            catch(RuntimeException e) {
                results.add(result(rule,null,RuleStatus.INVALID,"Invalid report data","Provide a valid "+TYPES.get(metric)+" report"));
                continue;
            }
            int cmp=observed.compareTo(rule.thresholdValue());
            boolean pass=switch(rule.operator()) { case "GTE" -> cmp>=0; case "LTE" -> cmp<=0; default -> cmp==0; };
            results.add(result(rule,observed,pass?RuleStatus.PASS:RuleStatus.FAIL,
                pass?"Configured threshold satisfied":"Configured threshold not satisfied",
                pass?null:recommend(rule,observed)));
        }
        Verdict verdict=global || results.stream().anyMatch(r->r.status()==RuleStatus.INVALID)?Verdict.INVALID_EVIDENCE:
            results.stream().anyMatch(r->r.status()==RuleStatus.MISSING)?Verdict.INCOMPLETE:
            results.stream().anyMatch(r->r.status()==RuleStatus.FAIL)?Verdict.FAIL:Verdict.PASS;
        return new Decision(verdict,List.copyOf(results));
    }
    private boolean validRule(Rule r) {
        BigDecimal v=r.thresholdValue();
        if(v==null || v.signum()<0 || v.scale()>4) return false;
        if(BOOL.contains(r.metric())) return "EQ".equals(r.operator()) && v.compareTo(BigDecimal.ONE)==0;
        if(PERCENT.contains(r.metric())) return "GTE".equals(r.operator()) && v.compareTo(HUNDRED)<=0;
        return "LTE".equals(r.operator()) && v.stripTrailingZeros().scale()<=0;
    }
    private BigDecimal number(Map<String,Object> data,String key,boolean percent) {
        if(data==null || !(data.get(key) instanceof Number n)) throw new IllegalArgumentException();
        BigDecimal value=new BigDecimal(n.toString());
        if(value.signum()<0 || (percent?value.compareTo(HUNDRED)>0:value.stripTrailingZeros().scale()>0))
            throw new IllegalArgumentException();
        return value;
    }
    private BigDecimal bool(Map<String,Object> data,String key) {
        if(data==null || !(data.get(key) instanceof Boolean b)) throw new IllegalArgumentException();
        return b?BigDecimal.ONE:BigDecimal.ZERO;
    }
    private BigDecimal extract(String metric,Map<String,Object> data) {
        return switch(metric) {
            case "TEST_PASS_RATE" -> {
                var total=number(data,"total",false); var passed=number(data,"passed",false);
                if(total.signum()==0 || passed.compareTo(total)>0) throw new IllegalArgumentException();
                // Truncation at 8 decimals prevents an almost-perfect run rounding to 100%.
                yield passed.multiply(HUNDRED).divide(total,8,RoundingMode.DOWN);
            }
            case "CODE_COVERAGE" -> number(data,"coveragePercent",true);
            case "CRITICAL_VULNERABILITIES" -> number(data,"criticalCount",false);
            case "HIGH_VULNERABILITIES" -> number(data,"highCount",false);
            case "BUILD_SUCCESS" -> bool(data,"success");
            case "DEPENDENCY_SCAN_PRESENT" -> bool(data,"completed");
            default -> throw new IllegalArgumentException();
        };
    }
    private Result result(Rule rule,BigDecimal observed,RuleStatus status,String reason,String recommendation) {
        return new Result(rule.metric(),rule.operator(),rule.thresholdValue(),observed,status,reason,recommendation);
    }
    private String recommend(Rule rule,BigDecimal observed) {
        if(PERCENT.contains(rule.metric()))
            return "Increase by at least "+rule.thresholdValue().subtract(observed).stripTrailingZeros().toPlainString()+" percentage points";
        if(BOOL.contains(rule.metric()))
            return "Complete "+TYPES.get(rule.metric())+" successfully and import a new report";
        return "Resolve "+observed.subtract(rule.thresholdValue()).stripTrailingZeros().toPlainString()+" findings and provide a new report";
    }
}
