package com.releaseguard.application;
import com.releaseguard.application.service.CatalogService;
import com.releaseguard.application.dto.CatalogDtos.*;
import com.releaseguard.application.model.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.NONE)
class CatalogTest {
    @org.junit.jupiter.api.BeforeEach void authenticate() {
        var jwt=org.springframework.security.oauth2.jwt.Jwt.withTokenValue("test")
            .header("alg","RS256").subject("test-subject").build();
        org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(
            new org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken(jwt,java.util.List.of()));
    }
    @org.junit.jupiter.api.AfterEach void clearIdentity() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }

    @Autowired CatalogService catalog;
    private PolicyInput policy(int threshold) {
        return new PolicyInput(true,24,List.of(new RuleInput(Metric.CODE_COVERAGE,RuleOperator.GTE,BigDecimal.valueOf(threshold))));
    }
    @Test void versioningAndImmutability() {
        var a=catalog.create(new ApplicationInput("inventory","Inventory",null,null,Set.of("java")));
        var e=catalog.createEnvironment(a.id(),new EnvironmentInput("PROD","Production"));
        var p=catalog.createPolicy(e.id(),policy(80));
        catalog.updateDraft(p.id(),policy(82));
        catalog.activate(p.id());
        var p2=catalog.createPolicy(e.id(),policy(90));
        catalog.activate(p2.id());
        assertEquals(PolicyStatus.ARCHIVED,catalog.policy(p.id()).status());
        assertEquals(p2.id(),catalog.resolve(e.id()).policy().id());
        assertThrows(ResponseStatusException.class,()->catalog.updateDraft(p.id(),policy(70)));
    }
    @Test void invalidRulesRejected() {
        var a=catalog.create(new ApplicationInput("invalid","Invalid",null,null,Set.of()));
        var e=catalog.createEnvironment(a.id(),new EnvironmentInput("DEV","Dev"));
        assertThrows(ResponseStatusException.class,()->catalog.createPolicy(e.id(),policy(101)));
        var rule=new RuleInput(Metric.CODE_COVERAGE,RuleOperator.GTE,BigDecimal.TEN);
        assertThrows(ResponseStatusException.class,()->catalog.createPolicy(e.id(),new PolicyInput(false,null,List.of(rule,rule))));
    }
}
