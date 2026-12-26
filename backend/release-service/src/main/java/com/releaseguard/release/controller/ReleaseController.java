package com.releaseguard.release.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import com.releaseguard.release.service.ReleaseService;
import com.releaseguard.release.dto.ReleaseDtos.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import jakarta.validation.Valid;
import java.util.List;
@RestController
@RequestMapping("/api")
public class ReleaseController {
    private final ReleaseService service;
    private final com.releaseguard.release.service.ApprovalService approvals;
    public record ApprovalInput(@jakarta.validation.constraints.NotNull com.releaseguard.release.service.ApprovalService.Decision decision,
        @jakarta.validation.constraints.NotBlank @jakarta.validation.constraints.Size(max=1000) String comment) {}
    public ReleaseController(ReleaseService service,com.releaseguard.release.service.ApprovalService approvals) {
        this.service=service; this.approvals=approvals;
    }
    @PreAuthorize("hasRole('REVIEWER')")
    @PostMapping("/submissions/{id}/approval")
    public com.releaseguard.release.service.ApprovalService.View approval(@PathVariable Long id,@Valid @RequestBody ApprovalInput in) {
        return approvals.review(id,in.decision(),in.comment());
    }
    private Pageable page(Pageable p) { return PageRequest.of(p.getPageNumber(),Math.min(p.getPageSize(),100),Sort.by("id")); }
    @PreAuthorize("hasRole('DEVELOPER')")
    @PostMapping("/releases")
    public ResponseEntity<ReleaseView> create(@Valid @RequestBody ReleaseInput in) { return ResponseEntity.status(201).body(service.create(in)); }
    @GetMapping("/releases") public Page<ReleaseView> list(@PageableDefault(size=20) Pageable p) { return service.list(page(p)); }
    @GetMapping("/releases/{id}") public ReleaseView get(@PathVariable Long id) { return service.get(id); }
    @PreAuthorize("hasRole('DEVELOPER')")
    @PostMapping("/releases/{id}/evidence-bundles")
    public ResponseEntity<BundleView> bundle(@PathVariable Long id,@Valid @RequestBody BundleInput in) {
        return ResponseEntity.status(201).body(service.importBundle(id,in));
    }
    @GetMapping("/releases/{id}/evidence-bundles") public List<BundleView> bundles(@PathVariable Long id) { return service.bundles(id); }
    @GetMapping("/evidence-bundles/{id}") public BundleView bundle(@PathVariable Long id) { return service.bundle(id); }
    @PreAuthorize("hasRole('DEVELOPER')")
    @PostMapping("/releases/{id}/submissions")
    public ResponseEntity<SubmissionView> submit(@PathVariable Long id,@Valid @RequestBody SubmissionInput in) {
        return ResponseEntity.accepted().body(service.submit(id,in));
    }
    @GetMapping("/submissions/{id}") public SubmissionView submission(@PathVariable Long id) { return service.submission(id); }
    @GetMapping("/submissions") public Page<SubmissionView> submissions(@PageableDefault(size=20) Pageable p) {
        return service.submissions(page(p));
    }
}
