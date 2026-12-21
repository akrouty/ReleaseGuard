package com.releaseguard.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;

public final class CurrentUser {
    private CurrentUser() {}
    public static String subject() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken token && token.isAuthenticated() &&
            token.getToken().getSubject() != null && !token.getToken().getSubject().isBlank())
            return token.getToken().getSubject();
        throw new AuthenticationCredentialsNotFoundException("JWT subject required");
    }
}
