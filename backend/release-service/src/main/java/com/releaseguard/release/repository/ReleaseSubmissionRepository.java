package com.releaseguard.release.repository;

import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import com.releaseguard.release.entity.*;
import java.util.*;
public interface ReleaseSubmissionRepository extends JpaRepository<ReleaseSubmission, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ReleaseSubmission s where s.id=:id")
    Optional<ReleaseSubmission> lockById(@Param("id") Long id);

}
