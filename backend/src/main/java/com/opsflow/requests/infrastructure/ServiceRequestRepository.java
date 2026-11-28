package com.opsflow.requests.infrastructure;

import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, UUID>,
        JpaSpecificationExecutor<ServiceRequest> {

    Optional<ServiceRequest> findByRequestKey(String requestKey);

    @Query("""
            SELECT sr FROM ServiceRequest sr
            WHERE sr.slaDueAt IS NOT NULL
              AND sr.slaDueAt <= :now
              AND sr.slaEscalatedAt IS NULL
              AND sr.status NOT IN :terminalStatuses
            ORDER BY sr.slaDueAt ASC
            """)
    List<ServiceRequest> findOverdueUnescalated(
            @Param("now") Instant now,
            @Param("terminalStatuses") Collection<RequestStatus> terminalStatuses,
            Pageable pageable
    );

    @Query("""
            SELECT sr FROM ServiceRequest sr
            WHERE sr.slaDueAt IS NOT NULL
              AND sr.slaDueAt <= :now
              AND sr.status NOT IN :terminalStatuses
              AND (:departmentId IS NULL OR sr.departmentId = :departmentId)
            ORDER BY sr.slaDueAt ASC
            """)
    Page<ServiceRequest> findOverdue(
            @Param("now") Instant now,
            @Param("terminalStatuses") Collection<RequestStatus> terminalStatuses,
            @Param("departmentId") UUID departmentId,
            Pageable pageable
    );
}
