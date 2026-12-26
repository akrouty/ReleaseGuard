package com.releaseguard.application.service;

import com.releaseguard.application.entity.*;
import com.releaseguard.application.repository.*;
import com.releaseguard.application.model.*;
import com.releaseguard.application.dto.CatalogDtos.*;
import com.releaseguard.application.mapper.CatalogMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.math.BigDecimal;
import java.util.*;
@Service
@Transactional
public class CatalogService {
    private final ApplicationRepository apps;
    private final TagRepository tags;
    private final DeploymentEnvironmentRepository environments;
    private final PolicyVersionRepository policies;
    private final CatalogMapper mapper;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
    public CatalogService(ApplicationRepository apps, TagRepository tags, DeploymentEnvironmentRepository environments,
                          PolicyVersionRepository policies, CatalogMapper mapper) {
        this.apps=apps; this.tags=tags; this.environments=environments; this.policies=policies; this.mapper=mapper;
    }
    private ResponseStatusException missing() { return new ResponseStatusException(HttpStatus.NOT_FOUND,"Resource not found"); }
    private ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT,message); }
    private Application app(Long id) { return apps.findById(id).orElseThrow(this::missing); }
    private DeploymentEnvironment env(Long id) { return environments.findById(id).orElseThrow(this::missing); }
    public ApplicationView create(ApplicationInput in) {
        Application a=new Application(); a.setCode(in.code()); a.setName(in.name()); a.setDescription(in.description());
        a.setRepositoryUrl(in.repositoryUrl()); a.setActive(true); a.setCreatedAt(Instant.now());
        a.setTags(resolveTags(in.tags())); return mapper.view(apps.save(a));
    }
    @Transactional(readOnly=true)
    public ApplicationView get(Long id) { return mapper.view(app(id)); }
    @Transactional(readOnly=true)
    public Page<ApplicationView> list(Pageable page) {
        Page<Application> selected=apps.findAll(page);
        if(selected.isEmpty()) return selected.map(mapper::view);
        // Collection fetch joins with pagination can force in-memory pagination.
        // Fetch only the selected IDs, then restore the original page order.
        var ids=selected.getContent().stream().map(Application::getId).toList();
        var loaded=apps.withTags(ids).stream().collect(java.util.stream.Collectors.toMap(Application::getId, a -> a));
        return selected.map(a -> mapper.view(loaded.get(a.getId())));
    }
    private Set<Tag> resolveTags(Set<String> labels) {
        Set<Tag> assigned=new HashSet<>();
        if(labels!=null) for(String label:labels) assigned.add(tags.findByLabel(label).orElseGet(() -> {
            Tag t=new Tag(); t.setLabel(label); return tags.save(t);
        }));
        return assigned;
    }
    public TagView createTag(TagInput in) {
        Tag t=new Tag(); t.setLabel(in.label()); t=tags.save(t); return new TagView(t.getId(),t.getLabel());
    }
    @Transactional(readOnly=true)
    public List<TagView> tags() { return tags.findAll().stream().map(t -> new TagView(t.getId(),t.getLabel())).toList(); }
    public ApplicationView updateApplication(Long id,ApplicationUpdate in) {
        Application a=app(id); a.setName(in.name()); a.setDescription(in.description());
        a.setRepositoryUrl(in.repositoryUrl()); a.setActive(in.active()); a.setTags(resolveTags(in.tags()));
        return mapper.view(a);
    }
    public EnvironmentView updateEnvironment(Long id,EnvironmentUpdate in) {
        DeploymentEnvironment e=environments.lockById(id).orElseThrow(this::missing);
        e.setName(in.name()); e.setActive(in.active()); return mapper.view(e);
    }
    public EnvironmentView createEnvironment(Long id, EnvironmentInput in) {
        DeploymentEnvironment e=new DeploymentEnvironment(); e.setApplication(app(id)); e.setCode(in.code());
        e.setName(in.name()); e.setActive(true); return mapper.view(environments.save(e));
    }
    @Transactional(readOnly=true)
    public List<EnvironmentView> environments(Long id) {
        app(id); return environments.findByApplicationId(id).stream().map(mapper::view).toList();
    }
    private void rules(PolicyVersion p, PolicyInput in) {
        Set<Metric> seen=EnumSet.noneOf(Metric.class);
        for(RuleInput r:in.rules()) {
            boolean bool=r.metric()==Metric.BUILD_SUCCESS || r.metric()==Metric.DEPENDENCY_SCAN_PRESENT;
            RuleOperator expected=bool?RuleOperator.EQ:
                (r.metric()==Metric.CODE_COVERAGE || r.metric()==Metric.TEST_PASS_RATE?RuleOperator.GTE:RuleOperator.LTE);
            BigDecimal v=r.thresholdValue();
            if(!seen.add(r.metric()) || r.operator()!=expected || v.signum()<0 || v.scale()>4 ||
                (bool && v.compareTo(BigDecimal.ONE)!=0) ||
                ((r.metric()==Metric.CODE_COVERAGE || r.metric()==Metric.TEST_PASS_RATE) && v.compareTo(BigDecimal.valueOf(100))>0) ||
                ((r.metric()==Metric.CRITICAL_VULNERABILITIES || r.metric()==Metric.HIGH_VULNERABILITIES) && v.stripTrailingZeros().scale()>0))
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid or duplicate rule");
            PolicyRule rule=p.getRules().stream().filter(existing -> existing.getMetric()==r.metric()).findFirst().orElse(null);
            if(rule==null) { rule=new PolicyRule(); rule.setPolicy(p); rule.setMetric(r.metric()); p.getRules().add(rule); }
            rule.setOperator(r.operator());
            rule.setThresholdValue(v);
        }
        p.getRules().removeIf(rule -> !seen.contains(rule.getMetric()));
    }
    public PolicyView createPolicy(Long id, PolicyInput in) {
        DeploymentEnvironment e=environments.lockById(id).orElseThrow(this::missing);
        int version=policies.findByEnvironmentIdOrderByVersionDesc(id).stream().mapToInt(PolicyVersion::getVersion).max().orElse(0)+1;
        PolicyVersion p=new PolicyVersion(); p.setEnvironment(e); p.setVersion(version); p.setStatus(PolicyStatus.DRAFT);
        p.setCreatedBy(com.releaseguard.security.CurrentUser.subject()); p.setCreatedAt(Instant.now()); p.setManualApprovalRequired(in.manualApprovalRequired());
        p.setMaxReportAgeHours(in.maxReportAgeHours()); p.setRules(new ArrayList<>()); rules(p,in);
        return mapper.view(policies.save(p));
    }
    public PolicyView updateDraft(Long id, PolicyInput in) {
        PolicyVersion p=policies.detail(id).orElseThrow(this::missing);
        environments.lockById(p.getEnvironment().getId()).orElseThrow(this::missing);
        em.refresh(p);
        // Re-read after locking the environment to serialize draft edits with activation.
        if(p.getStatus()!=PolicyStatus.DRAFT) throw conflict("Published policies are immutable");
        p.setManualApprovalRequired(in.manualApprovalRequired()); p.setMaxReportAgeHours(in.maxReportAgeHours());
        rules(p,in); return mapper.view(p);
    }
    public PolicyView activate(Long id) {
        PolicyVersion p=policies.detail(id).orElseThrow(this::missing);
        Long envId=p.getEnvironment().getId();
        environments.lockById(envId).orElseThrow(this::missing);
        em.refresh(p);
        if(p.getStatus()!=PolicyStatus.DRAFT || p.getRules().isEmpty()) throw conflict("Only a non-empty draft can be activated");
        policies.findByEnvironmentIdAndStatus(envId,PolicyStatus.ACTIVE).ifPresent(old -> old.setStatus(PolicyStatus.ARCHIVED));
        p.setStatus(PolicyStatus.ACTIVE); p.setActivatedAt(Instant.now()); return mapper.view(p);
    }
    @Transactional(readOnly=true)
    public PolicyView policy(Long id) { return mapper.view(policies.detail(id).orElseThrow(this::missing)); }
    @Transactional(readOnly=true)
    public List<PolicyView> policies(Long id) {
        env(id); return policies.withRulesByEnvironment(id).stream().map(mapper::view).toList();
    }
    @Transactional(readOnly=true)
    public Resolution resolve(Long id) {
        DeploymentEnvironment e=env(id);
        if(!e.isActive() || !e.getApplication().isActive()) throw conflict("Application or environment inactive");
        PolicyVersion p=policies.findByEnvironmentIdAndStatus(id,PolicyStatus.ACTIVE).orElseThrow(this::missing);
        return new Resolution(mapper.view(e.getApplication()),mapper.view(e),policy(p.getId()));
    }
}
