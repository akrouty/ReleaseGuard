package com.releaseguard.application.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.releaseguard.application.service.CatalogService;
import com.releaseguard.application.dto.CatalogDtos.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import jakarta.validation.Valid;
import java.util.List;
@RestController
@RequestMapping("/api")
public class CatalogController {
    private final CatalogService service;
    public CatalogController(CatalogService service) { this.service=service; }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/applications")
    public ResponseEntity<ApplicationView> create(@Valid @RequestBody ApplicationInput in) { return ResponseEntity.status(201).body(service.create(in)); }
    @GetMapping("/applications")
    public Page<ApplicationView> list(@PageableDefault(size=20,sort="id") Pageable page) {
        return service.list(PageRequest.of(page.getPageNumber(),Math.min(page.getPageSize(),100),Sort.by("id")));
    }
    @GetMapping("/applications/{id}")
    public ApplicationView get(@PathVariable Long id) { return service.get(id); }
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/applications/{id}")
    public ApplicationView updateApplication(@PathVariable Long id,@Valid @RequestBody ApplicationUpdate in) {
        return service.updateApplication(id,in);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/tags")
    public ResponseEntity<TagView> tag(@Valid @RequestBody TagInput in) {
        return ResponseEntity.status(201).body(service.createTag(in));
    }
    @GetMapping("/tags") public List<TagView> tags() { return service.tags(); }
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/environments/{id}")
    public EnvironmentView updateEnvironment(@PathVariable Long id,@Valid @RequestBody EnvironmentUpdate in) {
        return service.updateEnvironment(id,in);
    }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/applications/{id}/environments")
    public ResponseEntity<EnvironmentView> environment(@PathVariable Long id,@Valid @RequestBody EnvironmentInput in) {
        return ResponseEntity.status(201).body(service.createEnvironment(id,in));
    }
    @GetMapping("/applications/{id}/environments")
    public List<EnvironmentView> environments(@PathVariable Long id) { return service.environments(id); }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/environments/{id}/policies")
    public ResponseEntity<PolicyView> policy(@PathVariable Long id,@Valid @RequestBody PolicyInput in) {
        return ResponseEntity.status(201).body(service.createPolicy(id,in));
    }
    @GetMapping("/environments/{id}/policies")
    public List<PolicyView> policies(@PathVariable Long id) { return service.policies(id); }
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/policies/{id}/draft")
    public PolicyView update(@PathVariable Long id,@Valid @RequestBody PolicyInput in) { return service.updateDraft(id,in); }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/policies/{id}/activate")
    public PolicyView activate(@PathVariable Long id) { return service.activate(id); }
    @GetMapping("/policies/{id}")
    public PolicyView getPolicy(@PathVariable Long id) { return service.policy(id); }
    @GetMapping("/environments/{id}/active-policy")
    public Resolution resolve(@PathVariable Long id) { return service.resolve(id); }
}
