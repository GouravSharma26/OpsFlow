package com.opsflow.common.security;

import com.opsflow.approvals.infrastructure.RequestApprovalRepository;
import com.opsflow.identity.domain.UserRole;
import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class AccessPolicyTest {

    private final AccessPolicy policy = new AccessPolicy(Mockito.mock(RequestApprovalRepository.class));

    @Test
    void draftIsVisibleOnlyToOwnerOrAdmin() {
        UUID deptId = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        UUID otherRequesterId = UUID.randomUUID();
        UUID managerId = UUID.randomUUID();

        ServiceRequest draft = new ServiceRequest(
                UUID.randomUUID(),
                "OPS-2026-00001",
                "Draft",
                "Draft body",
                UUID.randomUUID(),
                RequestPriority.MEDIUM,
                ownerId,
                deptId,
                Instant.parse("2026-11-27T10:00:00Z")
        );

        UserPrincipal owner = new UserPrincipal(ownerId, "o@opsflow.local", "Owner", UserRole.REQUESTER, deptId);
        UserPrincipal other = new UserPrincipal(otherRequesterId, "x@opsflow.local", "Other", UserRole.REQUESTER, deptId);
        UserPrincipal manager = new UserPrincipal(managerId, "m@opsflow.local", "Manager", UserRole.MANAGER, deptId);
        UserPrincipal admin = new UserPrincipal(UUID.randomUUID(), "a@opsflow.local", "Admin", UserRole.ADMIN, null);

        assertThat(policy.canViewRequest(owner, draft)).isTrue();
        assertThat(policy.canViewRequest(other, draft)).isFalse();
        assertThat(policy.canViewRequest(manager, draft)).isFalse();
        assertThat(policy.canViewRequest(admin, draft)).isTrue();
    }

    @Test
    void requesterCannotViewInternalCommentsEvenOnOwnRequest() {
        UUID ownerId = UUID.randomUUID();
        UUID deptId = UUID.randomUUID();
        ServiceRequest request = new ServiceRequest(
                UUID.randomUUID(),
                "OPS-2026-00002",
                "Req",
                "Body",
                UUID.randomUUID(),
                RequestPriority.HIGH,
                ownerId,
                deptId,
                Instant.parse("2026-11-27T10:00:00Z")
        );
        ReflectionTestUtils.setField(request, "status", RequestStatus.IN_PROGRESS);

        UserPrincipal owner = new UserPrincipal(ownerId, "o@opsflow.local", "Owner", UserRole.REQUESTER, deptId);
        UserPrincipal deptAgent = new UserPrincipal(UUID.randomUUID(), "ag@opsflow.local", "Agent", UserRole.AGENT, deptId);
        UserPrincipal otherDeptAgent = new UserPrincipal(UUID.randomUUID(), "ag2@opsflow.local", "Agent 2", UserRole.AGENT, UUID.randomUUID());

        assertThat(policy.canViewInternalComments(owner, request)).isFalse();
        assertThat(policy.canViewInternalComments(deptAgent, request)).isTrue();
        assertThat(policy.canViewInternalComments(otherDeptAgent, request)).isFalse();
    }

    @Test
    void managerCanManageOnlyOwnDepartmentWhileAdminCanManageAny() {
        UUID deptA = UUID.randomUUID();
        UUID deptB = UUID.randomUUID();
        UserPrincipal managerA = new UserPrincipal(UUID.randomUUID(), "m@opsflow.local", "Mgr A", UserRole.MANAGER, deptA);
        UserPrincipal admin = new UserPrincipal(UUID.randomUUID(), "a@opsflow.local", "Admin", UserRole.ADMIN, null);

        assertThat(policy.canManageDepartment(managerA, deptA)).isTrue();
        assertThat(policy.canManageDepartment(managerA, deptB)).isFalse();
        assertThat(policy.canManageDepartment(admin, deptB)).isTrue();
    }
}
