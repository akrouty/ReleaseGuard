package com.releaseguard.security;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import static org.junit.jupiter.api.Assertions.*;

class AccessRulesTest {
    private UsernamePasswordAuthenticationToken role(String role) {
        return UsernamePasswordAuthenticationToken.authenticated("subject",null,
            List.of(new SimpleGrantedAuthority("ROLE_"+role)));
    }
    @Test void gatewayAndDirectEnforceSameRights() {
        for (boolean gateway : List.of(true,false)) {
            String prefix=gateway ? "/release-service" : "";
            assertTrue(AccessRules.permits("POST",prefix+"/api/outbox/id/retry",gateway,role("ADMIN")));
            assertFalse(AccessRules.permits("POST",prefix+"/api/outbox/id/retry",gateway,role("REVIEWER")));
            assertTrue(AccessRules.permits("POST",prefix+"/api/submissions/1/approval",gateway,role("REVIEWER")));
            assertFalse(AccessRules.permits("POST",prefix+"/api/submissions/1/approval",gateway,role("ADMIN")));
            assertFalse(AccessRules.permits("POST",prefix+"/api/releases",gateway,role("ADMIN")));
            assertTrue(AccessRules.permits("POST",prefix+"/api/releases",gateway,role("DEVELOPER")));
        }
    }
    @Test void onlyKnownRealmRolesAreMapped() {
        var jwt=Jwt.withTokenValue("test").header("alg","RS256").subject("subject")
            .claim("realm_access",java.util.Map.of("roles",List.of("ADMIN","other"))).build();
        assertEquals(List.of("ROLE_ADMIN"),RealmRoles.authorities(jwt).stream().map(a -> a.getAuthority()).toList());
    }
}
