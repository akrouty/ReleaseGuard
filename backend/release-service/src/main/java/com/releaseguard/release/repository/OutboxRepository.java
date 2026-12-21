package com.releaseguard.release.repository;
import com.releaseguard.release.entity.OutboxMessage;
import org.springframework.data.jpa.repository.*;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
public interface OutboxRepository extends JpaRepository<OutboxMessage,String> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<OutboxMessage> findTop20ByStateAndNextAttemptLessThanEqualOrderByNextAttempt(String state,Instant time);
}
