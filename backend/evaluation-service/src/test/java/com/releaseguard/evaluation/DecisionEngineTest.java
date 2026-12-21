package com.releaseguard.evaluation;
import com.releaseguard.evaluation.engine.DecisionEngine;
import com.releaseguard.events.Events.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class DecisionEngineTest {
    private final DecisionEngine engine=new DecisionEngine();
    private final Instant now=Instant.parse("2026-12-21T12:00:00Z");
    private final String sha="0123456789abcdef0123456789abcdef01234567";
    private Rule rule(String metric,String op,String threshold) { return new Rule(metric,op,new BigDecimal(threshold)); }
    private Report report(String type,Map<String,Object> data) { return new Report(type,"run",sha,now,data); }
    private Request request(List<Rule> rules,List<Report> reports,Integer age) {
        return new Request("event",1,now,"event","EvaluationRequested",1L,2L,3L,4L,sha,now,
            new Policy(5L,4L,1,"ACTIVE",true,age,rules),new Evidence(6L,"run",sha,reports));
    }
    @Test void boundariesAndRecommendations() {
        var rules=List.of(rule("CODE_COVERAGE","GTE","85"),rule("CRITICAL_VULNERABILITIES","LTE","0"));
        var pass=engine.evaluate(request(rules,List.of(report("CODE_QUALITY",Map.of("coveragePercent",85)),
            report("SECURITY_SCAN",Map.of("criticalCount",0,"highCount",0))),null));
        assertEquals(Verdict.PASS,pass.verdict());
        var fail=engine.evaluate(request(rules,List.of(report("CODE_QUALITY",Map.of("coveragePercent",72)),
            report("SECURITY_SCAN",Map.of("criticalCount",2,"highCount",0))),null));
        assertEquals(Verdict.FAIL,fail.verdict());
        assertTrue(fail.results().get(0).recommendation().contains("13"));
        assertTrue(fail.results().get(1).recommendation().contains("2"));
    }
    @Test void missingInvalidAndBoolean() {
        var rules=List.of(rule("BUILD_SUCCESS","EQ","1"),rule("TEST_PASS_RATE","GTE","100"));
        assertEquals(Verdict.INCOMPLETE,engine.evaluate(request(rules,List.of(report("BUILD",Map.of("success",true))),null)).verdict());
        assertEquals(Verdict.INVALID_EVIDENCE,engine.evaluate(request(rules,List.of(report("UNIT_TESTS",Map.of("total",0,"passed",0))),null)).verdict());
        var bool=List.of(rule("BUILD_SUCCESS","EQ","1"));
        assertEquals(Verdict.FAIL,engine.evaluate(request(bool,List.of(report("BUILD",Map.of("success",false))),null)).verdict());
        assertEquals(Verdict.INVALID_EVIDENCE,engine.evaluate(request(bool,List.of(report("BUILD",Map.of("success","true"))),null)).verdict());
        assertEquals(Verdict.INVALID_EVIDENCE,engine.evaluate(request(List.of(rule("BUILD_SUCCESS","EQ","0")),
            List.of(report("BUILD",Map.of("success",false))),null)).verdict());
        assertEquals(Verdict.FAIL,engine.evaluate(request(List.of(rule("DEPENDENCY_SCAN_PRESENT","EQ","1")),
            List.of(report("DEPENDENCY_SCAN",Map.of("completed",false))),null)).verdict());
    }
    @Test void provenanceAgeAndRate() {
        var rules=List.of(rule("TEST_PASS_RATE","GTE","100"));
        var data=Map.<String,Object>of("total",100000000000L,"passed",99999999999L);
        assertEquals(Verdict.FAIL,engine.evaluate(request(rules,List.of(report("UNIT_TESTS",data)),null)).verdict());
        var old=new Report("UNIT_TESTS","run",sha,now.minusSeconds(7201),Map.of("total",1,"passed",1));
        assertEquals(Verdict.INCOMPLETE,engine.evaluate(request(rules,List.of(old),2)).verdict());
        var wrong=new Report("UNIT_TESTS","other",sha,now,Map.of("total",1,"passed",1));
        assertEquals(Verdict.INVALID_EVIDENCE,engine.evaluate(request(rules,List.of(wrong),null)).verdict());
        var future=new Report("UNIT_TESTS","run",sha,now.plusSeconds(1),Map.of("total",1,"passed",1));
        assertEquals(Verdict.INVALID_EVIDENCE,engine.evaluate(request(rules,List.of(future),null)).verdict());
    }
}
