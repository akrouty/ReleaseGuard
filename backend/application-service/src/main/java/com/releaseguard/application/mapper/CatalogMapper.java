package com.releaseguard.application.mapper;

import com.releaseguard.application.entity.*;
import com.releaseguard.application.dto.CatalogDtos.*;
import org.springframework.stereotype.Component;
import java.util.stream.Collectors;
@Component
public class CatalogMapper {
    public ApplicationView view(Application a) {
        return new ApplicationView(a.getId(),a.getCode(),a.getName(),a.getDescription(),a.getRepositoryUrl(),
            a.isActive(),a.getCreatedAt(),a.getTags().stream().map(Tag::getLabel).collect(Collectors.toSet()));
    }
    public EnvironmentView view(DeploymentEnvironment e) {
        return new EnvironmentView(e.getId(),e.getApplication().getId(),e.getCode(),e.getName(),e.isActive());
    }
    public PolicyView view(PolicyVersion p) {
        return new PolicyView(p.getId(),p.getEnvironment().getId(),p.getVersion(),p.getStatus(),
            p.isManualApprovalRequired(),p.getMaxReportAgeHours(),p.getCreatedBy(),p.getCreatedAt(),p.getActivatedAt(),
            p.getRules().stream().map(r -> new RuleInput(r.getMetric(),r.getOperator(),r.getThresholdValue())).toList());
    }
}
