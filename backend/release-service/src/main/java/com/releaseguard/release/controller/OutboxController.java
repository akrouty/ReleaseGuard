package com.releaseguard.release.controller;
import org.springframework.security.access.prepost.PreAuthorize;
import com.releaseguard.release.service.OutboxPublisher;
import org.springframework.web.bind.annotation.*;
@RestController
public class OutboxController {
    private final OutboxPublisher publisher;
    public OutboxController(OutboxPublisher publisher) { this.publisher=publisher; }
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/api/outbox/{id}/retry") public void retry(@PathVariable String id) { publisher.retry(id); }
}
