package com.releaseguard.evaluation.config;
import com.releaseguard.evaluation.engine.DecisionEngine;
import org.springframework.context.annotation.*;
@Configuration
public class EngineConfig {
    @Bean DecisionEngine engine() { return new DecisionEngine(); }
}
