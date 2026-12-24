package com.releaseguard.evaluation.controller;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(assignableTypes = SimulationController.class)
public class SimulationErrors {
    public record Error(String code, String message, List<String> details) {}

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Error> invalidInput(MethodArgumentNotValidException exception) {
        var details = exception.getBindingResult().getFieldErrors().stream()
            .map(error -> error.getField() + ": " + error.getDefaultMessage()).toList();
        return ResponseEntity.badRequest().body(new Error("INVALID_INPUT", "Invalid simulation request", details));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Error> status(ResponseStatusException exception) {
        var status = exception.getStatusCode();
        return ResponseEntity.status(status).body(new Error("HTTP_" + status.value(),
            exception.getReason() == null ? "Simulation request failed" : exception.getReason(), List.of()));
    }
}