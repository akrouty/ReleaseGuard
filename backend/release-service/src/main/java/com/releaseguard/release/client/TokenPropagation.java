package com.releaseguard.release.client;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

@Configuration
public class TokenPropagation {
    @Bean RequestInterceptor forwardJwt() {
        return template -> {
            var auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth instanceof JwtAuthenticationToken token && token.isAuthenticated())
                template.header("Authorization", "Bearer " + token.getToken().getTokenValue());
            else throw new IllegalStateException("Authenticated JWT required for catalog call");
        };
    }
}
