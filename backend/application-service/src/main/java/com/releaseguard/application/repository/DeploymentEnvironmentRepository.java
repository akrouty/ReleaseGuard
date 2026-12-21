package com.releaseguard.application.repository;

import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import com.releaseguard.application.entity.*;
import java.util.*;
public interface DeploymentEnvironmentRepository extends JpaRepository<DeploymentEnvironment, Long> {

    List<DeploymentEnvironment> findByApplicationId(Long id);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from DeploymentEnvironment e where e.id = :id")
    Optional<DeploymentEnvironment> lockById(@Param("id") Long id);

}
