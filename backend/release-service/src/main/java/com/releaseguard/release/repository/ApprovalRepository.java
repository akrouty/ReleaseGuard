package com.releaseguard.release.repository;
import com.releaseguard.release.entity.Approval;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ApprovalRepository extends JpaRepository<Approval,Long> {}
