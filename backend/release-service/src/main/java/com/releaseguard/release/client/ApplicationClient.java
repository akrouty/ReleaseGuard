package com.releaseguard.release.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.math.BigDecimal;
@FeignClient(name="application-service")
public interface ApplicationClient {
    record ApplicationInfo(Long id, boolean active) {}
    record EnvironmentInfo(Long id,Long applicationId,boolean active) {}
    record Rule(String metric,String operator,BigDecimal thresholdValue) {}
    record Policy(Long id,Long environmentId,int version,String status,boolean manualApprovalRequired,
        Integer maxReportAgeHours,List<Rule> rules) {}
    record Resolution(ApplicationInfo application,EnvironmentInfo environment,Policy policy) {}
    @GetMapping("/api/applications/{id}") ApplicationInfo application(@PathVariable("id") Long id);
    @GetMapping("/api/environments/{id}/active-policy") Resolution resolve(@PathVariable("id") Long id);
}
