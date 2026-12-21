package com.releaseguard.security;

import java.util.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

public final class RealmRoles {
    private RealmRoles() {}
    private static final Set<String> ALLOWED = Set.of("DEVELOPER", "REVIEWER", "ADMIN");
    public static Collection<GrantedAuthority> authorities(Jwt jwt) {
        Object realm = jwt.getClaims().get("realm_access");
        if (!(realm instanceof Map<?, ?> map) || !(map.get("roles") instanceof Collection<?> roles)) return List.of();
        return roles.stream().filter(String.class::isInstance).map(String.class::cast)
            .filter(ALLOWED::contains).distinct().<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
    }
}
