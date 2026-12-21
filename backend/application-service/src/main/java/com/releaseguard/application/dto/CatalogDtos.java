package com.releaseguard.application.dto;

import com.releaseguard.application.model.*;
import jakarta.validation.constraints.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
public final class CatalogDtos {
    private CatalogDtos() {}
    public record ApplicationInput(@NotBlank String code, @NotBlank String name, String description,
        String repositoryUrl, Set<@NotBlank String> tags) {}
    public record ApplicationView(Long id, String code, String name, String description, String repositoryUrl,
        boolean active, Instant createdAt, Set<String> tags) {}
    public record TagInput(@NotBlank String label) {}
    public record TagView(Long id,String label) {}
    public record ApplicationUpdate(@NotBlank String name,String description,String repositoryUrl,
        boolean active,Set<@NotBlank String> tags) {}
    public record EnvironmentUpdate(@NotBlank String name,boolean active) {}
    public record EnvironmentInput(@NotBlank String code, @NotBlank String name) {}
    public record EnvironmentView(Long id, Long applicationId, String code, String name, boolean active) {}
    public record RuleInput(@NotNull Metric metric, @NotNull RuleOperator operator, @NotNull @DecimalMin("0") BigDecimal thresholdValue) {}
    public record PolicyInput(boolean manualApprovalRequired, @Positive Integer maxReportAgeHours,
        @NotEmpty List<@Valid RuleInput> rules) {}
    public record PolicyView(Long id, Long environmentId, int version, PolicyStatus status,
        boolean manualApprovalRequired, Integer maxReportAgeHours, String createdBy, Instant createdAt,
        Instant activatedAt, List<RuleInput> rules) {}
    public record Resolution(ApplicationView application, EnvironmentView environment, PolicyView policy) {}
}
