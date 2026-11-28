package com.opsflow.notifications.domain;

public enum OutboxStatus {
    PENDING,
    PROCESSING,
    DELIVERED,
    FAILED
}
