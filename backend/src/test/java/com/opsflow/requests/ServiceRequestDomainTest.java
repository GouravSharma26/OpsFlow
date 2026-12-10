package com.opsflow.requests;

import com.opsflow.common.api.ApiException;
import com.opsflow.requests.domain.RequestPriority;
import com.opsflow.requests.domain.RequestStatus;
import com.opsflow.requests.domain.ServiceRequest;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceRequestDomainTest {

    private final Instant t0 = Instant.parse("2026-12-10T09:00:00Z");

    private ServiceRequest newDraft() {
        return new ServiceRequest(
                UUID.randomUUID(),
                "OPS-2026-00001",
                "Test Request",
                "Test Description",
                UUID.randomUUID(),
                RequestPriority.MEDIUM,
                UUID.randomUUID(),
                UUID.randomUUID(),
                t0
        );
    }

    @Test
    void enforcesLegalLifecycleTransitionsAndInvariants() {
        ServiceRequest req = newDraft();
        assertThat(req.getStatus()).isEqualTo(RequestStatus.DRAFT);

        req.submit(false, t0.plusSeconds(10));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.APPROVED);

        req.assign(UUID.randomUUID(), t0.plusSeconds(20));
        req.startProgress(t0.plusSeconds(30));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);

        req.waitForRequester(t0.plusSeconds(40));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.WAITING_FOR_REQUESTER);

        req.resumeProgress(t0.plusSeconds(50));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.IN_PROGRESS);

        assertThatThrownBy(() -> req.resolve("   ", t0.plusSeconds(60)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("resolution summary");

        req.resolve("Fixed root cause.", t0.plusSeconds(65));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.RESOLVED);
        assertThat(req.getResolvedAt()).isEqualTo(t0.plusSeconds(65));

        req.close(t0.plusSeconds(70));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.CLOSED);
        assertThat(req.getClosedAt()).isEqualTo(t0.plusSeconds(70));

        req.reopen(t0.plusSeconds(80));
        assertThat(req.getStatus()).isEqualTo(RequestStatus.REOPENED);
        assertThat(req.getResolvedAt()).isNull();
        assertThat(req.getClosedAt()).isNull();
    }

    @Test
    void rejectsIllegalTransitions() {
        ServiceRequest draft = newDraft();

        assertThatThrownBy(() -> draft.startProgress(t0))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> draft.close(t0))
                .isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> draft.assign(UUID.randomUUID(), t0))
                .isInstanceOf(ApiException.class);
    }
}
