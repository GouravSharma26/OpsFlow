package com.opsflow.common.security;

import com.opsflow.approvals.infrastructure.RequestApprovalRepository;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Centralizes object-level authorization rules for OpsFlow domain aggregates.
 */
@Component("accessPolicy")
public class AccessPolicy {

    private final RequestApprovalRepository approvalRepository;

    public AccessPolicy(RequestApprovalRepository approvalRepository) {
        this.approvalRepository = approvalRepository;
    }

    public boolean canViewRequest(UserPrincipal actor, ServiceRequest request) {
        if (actor == null || request == null) {
            return false;
        }
        if (actor.role() == UserRole.ADMIN) {
            return true;
        }
        boolean isOwner = actor.id().equals(request.getRequesterId());
        if (request.getStatus() == RequestStatus.DRAFT) {
            return isOwner;
        }
        if (approvalRepository.existsByRequestIdAndApproverId(request.getId(), actor.id())) {
            return true;
        }
        return switch (actor.role()) {
            case REQUESTER -> isOwner;
            case AGENT -> isOwner
                    || actor.id().equals(request.getAssigneeId())
                    || sameDepartment(actor, request.getDepartmentId());
            case MANAGER -> isOwner || sameDepartment(actor, request.getDepartmentId());
            case ADMIN -> true;
        };
    }

    public boolean canViewInternalComments(UserPrincipal actor, ServiceRequest request) {
        if (actor == null || actor.role() == UserRole.REQUESTER) {
            return false;
        }
        return canViewRequest(actor, request);
    }

    public boolean canManageDepartment(UserPrincipal actor, UUID departmentId) {
        if (actor == null) {
            return false;
        }
        if (actor.role() == UserRole.ADMIN) {
            return true;
        }
        return actor.role() == UserRole.MANAGER && sameDepartment(actor, departmentId);
    }

    private boolean sameDepartment(UserPrincipal actor, UUID departmentId) {
        return actor.departmentId() != null && actor.departmentId().equals(departmentId);
    }
}
