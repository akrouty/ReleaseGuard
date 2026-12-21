package com.releaseguard.gateway.config;

import com.releaseguard.security.*;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.authorization.AuthorizationDecision;

@Configuration
@EnableWebFluxSecurity
public class ApiSecurity {
    @Bean SecurityWebFilterChain gatewayChain(ServerHttpSecurity http) {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(RealmRoles::authorities);
        return http.csrf(c -> c.disable())
            .authorizeExchange(a -> a.pathMatchers("/actuator/health", "/actuator/health/**").permitAll()
                .anyExchange().access((auth, context) -> auth.<org.springframework.security.authorization.AuthorizationResult>map(authentication -> new AuthorizationDecision(
                    AccessRules.permits(context.getExchange().getRequest().getMethod().name(),
                        context.getExchange().getRequest().getPath().value(), true, authentication)))
                    .defaultIfEmpty(new AuthorizationDecision(false))))
            .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(new ReactiveJwtAuthenticationConverterAdapter(converter))))
            .build();
    }
}
