package com.releaseguard.evaluation.controller;
import org.springframework.security.access.prepost.PreAuthorize;
import com.releaseguard.evaluation.service.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
@RestController
public class EvaluationController {
    private final EvaluationQueries queries;
    private final OutboxPublisher publisher;
    public EvaluationController(EvaluationQueries queries,OutboxPublisher publisher) { this.queries=queries; this.publisher=publisher; }
    @GetMapping("/api/evaluations/{id}") public EvaluationQueries.View get(@PathVariable Long id) { return queries.get(id); }
    @GetMapping("/api/evaluations") public Page<EvaluationQueries.View> list(@PageableDefault(size=20) Pageable p) {
        return queries.list(PageRequest.of(p.getPageNumber(),Math.min(p.getPageSize(),100),Sort.by("id")));
    }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/outbox/{id}/retry") public void retry(@PathVariable String id) { publisher.retry(id); }
}
