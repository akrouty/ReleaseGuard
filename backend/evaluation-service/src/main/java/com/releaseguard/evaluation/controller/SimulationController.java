package com.releaseguard.evaluation.controller;
import org.springframework.security.access.prepost.PreAuthorize;
import com.releaseguard.evaluation.service.*;
import com.releaseguard.evaluation.service.SimulationDtos.*;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/simulations")
public class SimulationController {
    private final SimulationService service;
    public SimulationController(SimulationService service) { this.service=service; }
    private Pageable page(Pageable p,Sort sort) {
        return PageRequest.of(p.getPageNumber(),Math.min(p.getPageSize(),100),sort);
    }
    @PreAuthorize("hasAnyRole('REVIEWER','ADMIN')")
    @PostMapping public ResponseEntity<Run> create(@Valid @RequestBody Input input) {
        return ResponseEntity.status(201).body(service.create(input));
    }
    @GetMapping public Page<Run> list(@PageableDefault(size=20) Pageable p) {
        return service.list(page(p,Sort.by(Sort.Direction.DESC,"id")));
    }
    @GetMapping("/{id}") public Run get(@PathVariable Long id) { return service.get(id); }
    @GetMapping("/{id}/items") public Page<Item> items(@PathVariable Long id,@PageableDefault(size=20) Pageable p) {
        return service.items(id,page(p,Sort.by("id")));
    }
}
