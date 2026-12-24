package com.releaseguard.evaluation.service;

import com.releaseguard.evaluation.client.CatalogClient;
import com.releaseguard.evaluation.engine.DecisionEngine;
import com.releaseguard.evaluation.engine.DecisionEngine.Result;
import com.releaseguard.evaluation.entity.*;
import com.releaseguard.evaluation.repository.*;
import com.releaseguard.evaluation.service.SimulationDtos.*;
import com.releaseguard.events.Events.*;
import com.releaseguard.security.CurrentUser;
import feign.FeignException;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Service
public class SimulationService {
    private final CatalogClient catalog;
    private final EvaluationRepository history;
    private final SimulationRepository runs;
    private final SimulationItemRepository items;
    private final DecisionEngine engine;
    private final ObjectMapper json;
    public SimulationService(CatalogClient catalog,EvaluationRepository history,SimulationRepository runs,
        SimulationItemRepository items,DecisionEngine engine,ObjectMapper json) {
        this.catalog=catalog; this.history=history; this.runs=runs; this.items=items; this.engine=engine; this.json=json;
    }
    private ResponseStatusException error(HttpStatus status,String message) {
        return new ResponseStatusException(status,message);
    }
    private Policy policy(CatalogClient.Policy p,Long id,Long env) {
        if(p==null || p.status()==null || !Objects.equals(p.id(),id) || !Objects.equals(p.environmentId(),env) ||
           !Set.of("ACTIVE","DRAFT","ARCHIVED").contains(p.status()) || p.rules()==null)
            throw error(HttpStatus.BAD_REQUEST,"Policy does not belong to the selected environment");
        return new Policy(p.id(),p.environmentId(),p.version(),p.status(),p.manualApprovalRequired(),
            p.maxReportAgeHours(),p.rules().stream().map(r -> new Rule(r.metric(),r.operator(),r.thresholdValue())).toList());
    }
    private Policy[] resolve(Input in) {
        try {
            var app=catalog.application(in.applicationId());
            var envs=catalog.environments(in.applicationId());
            if(app==null || !Objects.equals(app.id(),in.applicationId()) || envs==null ||
               envs.stream().noneMatch(e -> Objects.equals(e.id(),in.environmentId()) &&
                   Objects.equals(e.applicationId(),in.applicationId())))
                throw error(HttpStatus.BAD_REQUEST,"Environment does not belong to the application");
            var baseline=policy(catalog.policy(in.baselinePolicyVersionId()),in.baselinePolicyVersionId(),in.environmentId());
            var candidate=Objects.equals(in.baselinePolicyVersionId(),in.candidatePolicyVersionId()) ? baseline :
                policy(catalog.policy(in.candidatePolicyVersionId()),in.candidatePolicyVersionId(),in.environmentId());
            return new Policy[]{baseline,candidate};
        } catch(FeignException.NotFound e) {
            throw error(HttpStatus.NOT_FOUND,"Application or policy not found");
        } catch(FeignException e) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE,"Catalog unavailable");
        }
    }
    private Request replay(Evaluation e,Policy policy,Evidence evidence) {
        // No event is sent. The historical request time controls freshness for both policies.
        return new Request(null,1,null,null,null,e.getSubmissionId(),e.getReleaseId(),e.getApplicationId(),
            e.getEnvironmentId(),e.getCommitSha(),e.getRequestedAt(),policy,evidence);
    }
    private Map<Verdict,Integer> counts() {
        Map<Verdict,Integer> m=new EnumMap<>(Verdict.class);
        for(var v:Verdict.values()) m.put(v,0);
        return m;
    }
    private void count(DecisionEngine.Decision d,Map<Verdict,Integer> counts,Map<String,Integer> blocking) {
        counts.merge(d.verdict(),1,Integer::sum);
        for(Result r:d.results()) if(r.status()!=RuleStatus.PASS)
            blocking.merge(r.metric()==null ? "UNKNOWN" : r.metric(),1,Integer::sum);
    }
    private Map<String,Integer> sorted(Map<String,Integer> counts) {
        Map<String,Integer> result=new LinkedHashMap<>();
        counts.entrySet().stream().sorted(Map.Entry.<String,Integer>comparingByValue().reversed()
            .thenComparing(Map.Entry.comparingByKey())).forEach(e -> result.put(e.getKey(),e.getValue()));
        return result;
    }
    private String transition(Verdict a,Verdict b) {
        if(a==Verdict.PASS && b!=Verdict.PASS) return "PASS_TO_NON_PASS";
        if(a!=Verdict.PASS && b==Verdict.PASS) return "NON_PASS_TO_PASS";
        return a==b ? "UNCHANGED" : "VERDICT_CHANGED";
    }
    @Transactional
    public Run create(Input in) {
        if(in.periodFrom()==null || in.periodTo()==null || !in.periodFrom().isBefore(in.periodTo()) ||
           in.periodFrom().isBefore(Instant.parse("1000-01-01T00:00:00Z")) ||
           in.periodTo().isAfter(Instant.parse("9999-12-31T23:59:59.999999Z")))
            throw error(HttpStatus.BAD_REQUEST,"Invalid period");
        int limit=in.limit()==null ? 500 : in.limit();
        if(limit<1 || limit>500) throw error(HttpStatus.BAD_REQUEST,"Limit must be between 1 and 500");
        String subject=CurrentUser.subject();
        Policy[] policies=resolve(in);
        // The query orders by request time and id. Both policies replay this exact page.
        Page<Evaluation> page=history.history(in.applicationId(),in.environmentId(),in.periodFrom(),in.periodTo(),
            PageRequest.of(0,limit));
        var run=new SimulationRun(in.applicationId(),in.environmentId(),policies[0].id(),policies[1].id(),
            in.periodFrom(),in.periodTo(),subject,limit,page.getTotalElements(),
            json.writeValueAsString(policies[0]),json.writeValueAsString(policies[1]));
        var before=counts(); var after=counts();
        Map<String,Integer> beforeRules=new HashMap<>(), afterRules=new HashMap<>();
        Set<Long> releases=new HashSet<>(), impacted=new HashSet<>();
        int down=0,up=0,changed=0;
        for(Evaluation e:page.getContent()) {
            Evidence evidence=json.readValue(e.getEvidenceSnapshot(),Evidence.class);
            var baseline=engine.evaluateForSimulation(replay(e,policies[0],evidence));
            var candidate=engine.evaluateForSimulation(replay(e,policies[1],evidence));
            count(baseline,before,beforeRules); count(candidate,after,afterRules);
            String transition=transition(baseline.verdict(),candidate.verdict());
            if(transition.equals("PASS_TO_NON_PASS")) down++;
            if(transition.equals("NON_PASS_TO_PASS")) up++;
            releases.add(e.getReleaseId());
            if(baseline.verdict()!=candidate.verdict()) { changed++; impacted.add(e.getReleaseId()); }
            run.add(new SimulationItem(run,e,baseline.verdict(),candidate.verdict(),transition,
                json.writeValueAsString(baseline.results()),json.writeValueAsString(candidate.results())));
        }
        var stats=new Statistics(before,after,sorted(beforeRules),sorted(afterRules));
        run.summarize(page.getNumberOfElements(),page.getTotalElements()>page.getNumberOfElements(),
            down,up,changed,releases.size(),impacted.size(),json.writeValueAsString(stats));
        return view(runs.save(run));
    }
    private Run view(SimulationRun r) {
        return new Run(r.getId(),r.getApplicationId(),r.getEnvironmentId(),
            json.readValue(r.getBaselineSnapshot(),Policy.class),json.readValue(r.getCandidateSnapshot(),Policy.class),
            r.getPeriodFrom(),r.getPeriodTo(),r.getCreatedAt(),r.getRequestedBy(),r.getSampleLimit(),
            r.getMatchingCount(),r.getSampleSize(),r.isTruncated(),r.getPassToNonPass(),r.getNonPassToPass(),
            r.getChangedVerdicts(),r.getDistinctReleases(),r.getImpactedReleases(),
            json.readValue(r.getStatistics(),Statistics.class));
    }
    private Item view(SimulationItem i) {
        var type=new TypeReference<List<Result>>() {};
        return new Item(i.getId(),i.getHistoricalEvaluationId(),i.getSubmissionId(),i.getReleaseId(),i.getRequestedAt(),
            i.getHistoricalVerdict(),i.getBaselineVerdict(),i.getCandidateVerdict(),i.getTransition(),
            json.readValue(i.getBaselineResults(),type),json.readValue(i.getCandidateResults(),type));
    }
    @Transactional(readOnly=true)
    public Run get(Long id) {
        return view(runs.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Simulation not found")));
    }
    @Transactional(readOnly=true)
    public Page<Run> list(Pageable page) { return runs.findAll(page).map(this::view); }
    @Transactional(readOnly=true)
    public Page<Item> items(Long id,Pageable page) {
        if(!runs.existsById(id)) throw error(HttpStatus.NOT_FOUND,"Simulation not found");
        return items.findByRunId(id,page).map(this::view);
    }
}
