package com.opsflow.requests.domain;

public enum RequestStatus {
    DRAFT,
    SUBMITTED,
    PENDING_APPROVAL,
    APPROVED,
    IN_PROGRESS,
    WAITING_FOR_REQUESTER,
    RESOLVED,
    CLOSED,
    REJECTED,
    CANCELLED,
    REOPENED
}
