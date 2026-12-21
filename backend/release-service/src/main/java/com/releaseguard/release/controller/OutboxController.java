package com.releaseguard.release.controller;
import com.releaseguard.release.service.OutboxPublisher;
import org.springframework.web.bind.annotation.*;
@RestController
public class OutboxController {
    private final OutboxPublisher publisher;
    public OutboxController(OutboxPublisher publisher) { this.publisher=publisher; }
    @PostMapping("/api/outbox/{id}/retry") public void retry(@PathVariable String id) { publisher.retry(id); }
}
