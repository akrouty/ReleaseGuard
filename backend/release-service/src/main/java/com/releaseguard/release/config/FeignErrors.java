package com.releaseguard.release.config;

import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
@Configuration
public class FeignErrors {
    @Bean ErrorDecoder errorDecoder() {
        return (method,response) -> new ResponseStatusException(
            response.status()==404 ? HttpStatus.NOT_FOUND :
            response.status()==409 ? HttpStatus.CONFLICT : HttpStatus.SERVICE_UNAVAILABLE,
            "Application service could not resolve the reference");
    }
}
