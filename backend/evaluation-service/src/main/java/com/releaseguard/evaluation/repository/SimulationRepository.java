package com.releaseguard.evaluation.repository;
import com.releaseguard.evaluation.entity.SimulationRun;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SimulationRepository extends JpaRepository<SimulationRun,Long> {}
