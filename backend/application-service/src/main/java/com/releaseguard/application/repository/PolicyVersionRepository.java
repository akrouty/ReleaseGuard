package com.releaseguard.application.repository;

import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import com.releaseguard.application.entity.*;
import java.util.*;
public interface PolicyVersionRepository extends JpaRepository<PolicyVersion, Long> {

    @EntityGraph(attributePaths={"rules", "environment", "environment.application"})
    @Query("select p from PolicyVersion p where p.id = :id")
    Optional<PolicyVersion> detail(@Param("id") Long id);
    List<PolicyVersion> findByEnvironmentIdOrderByVersionDesc(Long id);
    @EntityGraph(attributePaths={"rules", "environment"})
    @Query("select distinct p from PolicyVersion p where p.environment.id=:id order by p.version desc")
    List<PolicyVersion> withRulesByEnvironment(@Param("id") Long id);
    Optional<PolicyVersion> findByEnvironmentIdAndStatus(Long id, com.releaseguard.application.model.PolicyStatus status);

}
