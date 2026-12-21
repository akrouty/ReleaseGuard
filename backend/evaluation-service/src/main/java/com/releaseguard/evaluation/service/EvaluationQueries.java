package com.releaseguard.evaluation.service;
import com.releaseguard.evaluation.repository.EvaluationRepository;
import com.releaseguard.evaluation.entity.Evaluation;
import com.releaseguard.evaluation.engine.DecisionEngine.Result;
import com.releaseguard.events.Events.Verdict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
@Service @Transactional(readOnly=true)
public class EvaluationQueries {
    public record View(Long id,Long submissionId,Long releaseId,Long applicationId,Long environmentId,
        Long policyVersionId,String commitSha,Instant requestedAt,Instant evaluatedAt,Verdict verdict,List<Result> results) {}
    private final EvaluationRepository repository;
    public EvaluationQueries(EvaluationRepository repository) { this.repository=repository; }
    private View view(Evaluation e,boolean detail) {
        return new View(e.getId(),e.getSubmissionId(),e.getReleaseId(),e.getApplicationId(),e.getEnvironmentId(),
            e.getPolicyVersionId(),e.getCommitSha(),e.getRequestedAt(),e.getEvaluatedAt(),e.getVerdict(),
            detail?e.getResults().stream().map(r -> new Result(r.getMetric(),r.getOperator(),r.getExpectedValue(),
                r.getObservedValue(),r.getStatus(),r.getReason(),r.getRecommendation())).toList():List.of());
    }
    public View get(Long id) {
        return view(repository.detail(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluation not found")),true);
    }
    public Page<View> list(Pageable page) { return repository.findAll(page).map(e -> view(e,false)); }
}
