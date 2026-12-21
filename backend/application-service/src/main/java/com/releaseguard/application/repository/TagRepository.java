package com.releaseguard.application.repository;

import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
import com.releaseguard.application.entity.*;
import java.util.*;
public interface TagRepository extends JpaRepository<Tag, Long> {
Optional<Tag> findByLabel(String label);
}
