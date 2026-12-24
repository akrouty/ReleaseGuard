package com.releaseguard.security;

import java.util.Set;
import org.springframework.security.core.Authentication;

public final class AccessRules {
    private AccessRules() {}
    private static final Set<String> ALL = Set.of("DEVELOPER", "REVIEWER", "ADMIN");
    private static final Set<String> ADMIN = Set.of("ADMIN");
    private static final Set<String> DEVELOPER = Set.of("DEVELOPER");
    private static final Set<String> REVIEWER = Set.of("REVIEWER");
    private static final Set<String> NONE = Set.of();

    // The Gateway receives the service prefix. Each service checks the same rules again.
    public static boolean permits(String method, String path, boolean gateway, Authentication auth) {
        if (auth == null || !auth.isAuthenticated()) return false;
        if (gateway) {
            if (!path.matches("^/(application|release|evaluation)-service/api/.*")) return false;
            path = path.substring(path.indexOf("/api/"));
        }
        Set<String> roles = required(method, path);
        return auth.getAuthorities().stream().anyMatch(a ->
            a.getAuthority().startsWith("ROLE_") && roles.contains(a.getAuthority().substring(5)));
    }
    private static Set<String> required(String method, String path) {
        if (path.equals("/api/simulations") && method.equals("POST")) return Set.of("REVIEWER", "ADMIN");
        if (path.matches("/api/outbox/[^/]+/retry")) return method.equals("POST") ? ADMIN : NONE;
        if (path.matches("/api/submissions/[^/]+/approval")) return method.equals("POST") ? REVIEWER : NONE;
        if (method.equals("GET") && path.startsWith("/api/") && !path.startsWith("/api/outbox")) return ALL;
        if (method.equals("POST") || method.equals("PUT")) {
            if (path.matches("/api/(applications|tags)") && method.equals("POST") ||
                path.matches("/api/applications/[^/]+/environments") && method.equals("POST") ||
                path.matches("/api/environments/[^/]+/policies") && method.equals("POST") ||
                path.matches("/api/policies/[^/]+/(draft|activate)") ||
                path.matches("/api/(applications|environments)/[^/]+") && method.equals("PUT")) return ADMIN;
            if (method.equals("POST") && (path.equals("/api/releases") ||
                path.matches("/api/releases/[^/]+/(evidence-bundles|submissions)"))) return DEVELOPER;
        }
        return NONE;
    }
}
