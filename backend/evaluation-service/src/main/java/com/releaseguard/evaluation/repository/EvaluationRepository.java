package com.releaseguard.evaluation.repository;
import com.releaseguard.evaluation.entity.Evaluation;
import org.springframework.data.jpa.repository.*;
import java.util.Optional;
public interface EvaluationRepository extends JpaRepository<Evaluation,Long> {
    Optional<Evaluation> findBySubmissionId(Long id);
    @EntityGraph(attributePaths="results")
    @Query("select e from Evaluation e where e.id=:id")
    Optional<Evaluation> detail(Long id);
}
