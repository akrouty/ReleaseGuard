package com.releaseguard.evaluation.client;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name="application-service")
public interface CatalogClient {
    record Application(Long id) {}
    record Environment(Long id,Long applicationId) {}
    record Rule(String metric,String operator,BigDecimal thresholdValue) {}
    record Policy(Long id,Long environmentId,int version,String status,boolean manualApprovalRequired,
                  Integer maxReportAgeHours,List<Rule> rules) {}
    @GetMapping("/api/applications/{id}") Application application(@PathVariable("id") Long id);
    @GetMapping("/api/applications/{id}/environments") List<Environment> environments(@PathVariable("id") Long id);
    @GetMapping("/api/policies/{id}") Policy policy(@PathVariable("id") Long id);
}
