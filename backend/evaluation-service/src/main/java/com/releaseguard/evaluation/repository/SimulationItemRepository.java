package com.releaseguard.evaluation.repository;
import com.releaseguard.evaluation.entity.SimulationItem;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SimulationItemRepository extends JpaRepository<SimulationItem,Long> {
    Page<SimulationItem> findByRunId(Long id,Pageable page);
}
