package com.releaseguard.application;

import com.releaseguard.application.dto.CatalogDtos.*;
import com.releaseguard.application.mapper.CatalogMapper;
import com.releaseguard.application.model.*;
import com.releaseguard.application.repository.ApplicationRepository;
import com.releaseguard.application.repository.PolicyVersionRepository;
import com.releaseguard.application.service.CatalogService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import java.math.BigDecimal;
import java.util.*;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE, properties = {
    "spring.jpa.properties.hibernate.generate_statistics=true",
    "logging.level.org.hibernate.stat=OFF",
    "logging.level.org.hibernate.engine.internal.StatisticalLoggingSessionEventListener=OFF"
})
class CatalogQualityTest {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        String url = System.getenv("RG_NPLUS1_URL");
        if (url != null && !url.isBlank()) {
            properties.add("spring.datasource.url", () -> url);
            properties.add("spring.datasource.username", () -> System.getenv("DB_USERNAME"));
            properties.add("spring.datasource.password", () -> System.getenv("DB_PASSWORD"));
        }
    }

    @Autowired CatalogService catalog;
    @Autowired ApplicationRepository apps;
    @Autowired PolicyVersionRepository policies;
    @Autowired CatalogMapper mapper;
    @Autowired EntityManager em;
    @Autowired EntityManagerFactory emf;

    @BeforeEach void identity() {
        var jwt = Jwt.withTokenValue("test").header("alg", "RS256").subject("quality-test").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
    }
    @AfterEach void clearIdentity() { SecurityContextHolder.clearContext(); }

    @Test @Transactional
    void paginatedTagsAvoidNPlusOne() {
        String prefix = "n" + UUID.randomUUID().toString().substring(0, 8);
        for (int i = 0; i < 8; i++)
            catalog.create(new ApplicationInput(prefix + i, "Quality " + i, null, null, Set.of(prefix)));
        em.flush();
        em.clear();
        var statistics = emf.unwrap(SessionFactory.class).getStatistics();
        var page = PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "id"));
        statistics.clear();
        // Deliberately reproduce the old lazy mapping for comparison.
        var before = apps.findAll(page).map(mapper::view);
        long naive = statistics.getPrepareStatementCount();
        em.clear();
        statistics.clear();
        var after = catalog.list(page);
        long optimized = statistics.getPrepareStatementCount();
        assertEquals(before.getContent(), after.getContent());
        assertEquals(before.getTotalElements(), after.getTotalElements());
        assertTrue(naive >= 7, "Expected page query, count and one tag query per application");
        assertTrue(optimized <= 3 && optimized < naive, "Expected bounded fetch and count");
        System.out.printf("N_PLUS_ONE_SQL before=%d after=%d pageSize=5%n", naive, optimized);
    }

    private PolicyInput policy(int threshold) {
        return new PolicyInput(false, null, List.of(
            new RuleInput(Metric.CODE_COVERAGE, RuleOperator.GTE, BigDecimal.valueOf(threshold))));
    }

    @Test @Transactional
    void policyRulesAvoidNPlusOne() {
        String code = "pr" + UUID.randomUUID().toString().substring(0, 8);
        var app = catalog.create(new ApplicationInput(code, "Policy quality", null, null, Set.of()));
        var env = catalog.createEnvironment(app.id(), new EnvironmentInput("DEV", "Development"));
        for (int i = 0; i < 5; i++) catalog.createPolicy(env.id(), policy(80 + i));
        em.flush();
        em.clear();
        var statistics = emf.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
        var before = policies.findByEnvironmentIdOrderByVersionDesc(env.id()).stream().map(mapper::view).toList();
        long naive = statistics.getPrepareStatementCount();
        em.clear();
        statistics.clear();
        var after = policies.withRulesByEnvironment(env.id()).stream().map(mapper::view).toList();
        long optimized = statistics.getPrepareStatementCount();
        assertEquals(before, after);
        assertEquals(5, after.size());
        assertTrue(naive >= 6);
        assertEquals(1, optimized);
        assertEquals(after, catalog.policies(env.id()));
        System.out.printf("POLICY_N_PLUS_ONE_SQL before=%d after=%d policies=5%n", naive, optimized);
    }

    @Test void invalidDraftUpdateRollsBackEarlierChanges() {
        String code = "tx" + UUID.randomUUID().toString().substring(0, 8);
        var app = catalog.create(new ApplicationInput(code, "Transaction test", null, null, Set.of()));
        var env = catalog.createEnvironment(app.id(), new EnvironmentInput("DEV", "Development"));
        var draft = catalog.createPolicy(env.id(), policy(80));
        var rule = new RuleInput(Metric.CODE_COVERAGE, RuleOperator.GTE, BigDecimal.valueOf(99));
        assertThrows(ResponseStatusException.class, () -> catalog.updateDraft(draft.id(),
            new PolicyInput(true, null, List.of(rule, rule))));
        var stored = catalog.policy(draft.id());
        assertFalse(stored.manualApprovalRequired());
        assertEquals(0, BigDecimal.valueOf(80).compareTo(stored.rules().getFirst().thresholdValue()));
        System.out.println("TRANSACTION_ROLLBACK draft unchanged");
    }
}
