package com.releaseguard.application.repository;

import com.releaseguard.application.entity.Application;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationRepository extends JpaRepository<Application, Long> {
    // Fetch the collection only after the page of application IDs has been selected.
    @EntityGraph(attributePaths = "tags")
    @Query("select distinct a from Application a where a.id in :ids")
    List<Application> withTags(@Param("ids") Collection<Long> ids);
}