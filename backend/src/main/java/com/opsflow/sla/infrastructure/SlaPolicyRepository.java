package com.opsflow.sla.infrastructure;

import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.sla.domain.SlaPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, UUID> {

    Optional<SlaPolicy> findFirstByPriorityAndActiveTrue(RequestPriority priority);

    List<SlaPolicy> findAllByOrderByPriorityAscCreatedAtDesc();
}
