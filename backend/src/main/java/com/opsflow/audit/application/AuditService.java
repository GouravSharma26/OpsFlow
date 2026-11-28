package com.opsflow.audit.application;

import com.opsflow.audit.api.AuditEventDetailResponse;
import com.opsflow.audit.api.AuditEventSummaryResponse;
import com.opsflow.audit.domain.AuditEvent;
import com.opsflow.audit.infrastructure.AuditEventRepository;
import com.opsflow.audit.infrastructure.AuditEventSpecifications;
import com.opsflow.common.api.ApiException;
import com.opsflow.common.api.PagedResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<AuditEventSummaryResponse> search(
            String action,
            String entityType,
            UUID entityId,
            UUID actorId,
            Instant from,
            Instant to,
            int page,
            int size
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        var pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        var spec = AuditEventSpecifications.withFilters(action, entityType, entityId, actorId, from, to);

        return PagedResponse.from(
                auditEventRepository.findAll(spec, pageable).map(AuditEventSummaryResponse::from)
        );
    }

    @Transactional(readOnly = true)
    public AuditEventDetailResponse getById(UUID id) {
        AuditEvent event = auditEventRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Not Found",
                        "Audit event not found.", "AUDIT_EVENT_NOT_FOUND"));
        return AuditEventDetailResponse.from(event);
    }
}
