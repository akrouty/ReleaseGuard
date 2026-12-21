package com.releaseguard.application.config;
import org.springframework.context.annotation.*;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import tools.jackson.databind.cfg.EnumFeature;
@Configuration
public class StrictJsonConfig {
    @Bean JsonMapperBuilderCustomizer strictEnums() {
        return builder -> builder.enable(EnumFeature.FAIL_ON_NUMBERS_FOR_ENUMS);
    }
}