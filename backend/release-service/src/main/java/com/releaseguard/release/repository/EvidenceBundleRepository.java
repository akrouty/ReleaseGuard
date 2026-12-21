package com.releaseguard.release.repository;

import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import com.releaseguard.release.entity.*;
import java.util.*;
public interface EvidenceBundleRepository extends JpaRepository<EvidenceBundle, Long> {

    @EntityGraph(attributePaths={"reports", "release"})
    @Query("select b from EvidenceBundle b where b.id = :id")
    Optional<EvidenceBundle> detail(@Param("id") Long id);
    List<EvidenceBundle> findByReleaseId(Long id);

}
