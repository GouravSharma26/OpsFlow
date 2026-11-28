package com.opsflow.approvals.infrastructure;

import com.opsflow.approvals.domain.RequestApproval;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface RequestApprovalRepository extends JpaRepository<RequestApproval, UUID> {

    List<RequestApproval> findAllByRequestIdOrderByStageOrderAsc(UUID requestId);

    boolean existsByRequestIdAndApproverId(UUID requestId, UUID approverId);

    @Query("""
            SELECT ra FROM RequestApproval ra
            WHERE ra.approverId = :approverId
              AND ra.status = com.opsflow.approvals.domain.ApprovalStatus.PENDING
              AND ra.stageOrder = (
                  SELECT MIN(r2.stageOrder) FROM RequestApproval r2
                  WHERE r2.requestId = ra.requestId
                    AND r2.status = com.opsflow.approvals.domain.ApprovalStatus.PENDING
              )
            ORDER BY ra.createdAt ASC
            """)
    Page<RequestApproval> findActivePendingForApprover(@Param("approverId") UUID approverId, Pageable pageable);
}
