package com.opsflow.notifications.infrastructure;

import com.opsflow.notifications.domain.OutboxEvent;
import com.opsflow.notifications.domain.OutboxStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, UUID> {

    List<OutboxEvent> findAllByStatusAndAvailableAtLessThanEqualOrderByCreatedAtAsc(
            OutboxStatus status,
            Instant now,
            Pageable pageable
    );

    Page<OutboxEvent> findAllByStatusOrderByCreatedAtDesc(OutboxStatus status, Pageable pageable);
}
