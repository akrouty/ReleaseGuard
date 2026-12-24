package com.releaseguard.evaluation.repository;
import com.releaseguard.evaluation.entity.Evaluation;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
import java.time.Instant;
import org.springframework.data.domain.*;
import org.springframework.data.repository.query.Param;
public interface EvaluationRepository extends JpaRepository<Evaluation,Long> {
    Optional<Evaluation> findBySubmissionId(Long id);
    @Query(value="select e from Evaluation e where e.applicationId=:app and e.environmentId=:env and e.requestedAt>=:from and e.requestedAt<:to order by e.requestedAt desc,e.id desc",
           countQuery="select count(e) from Evaluation e where e.applicationId=:app and e.environmentId=:env and e.requestedAt>=:from and e.requestedAt<:to")
    Page<Evaluation> history(@Param("app") Long app,@Param("env") Long env,@Param("from") Instant from,
        @Param("to") Instant to,Pageable page);
    @EntityGraph(attributePaths="results")
    @Query("select e from Evaluation e where e.id=:id")
    Optional<Evaluation> detail(Long id);
}
