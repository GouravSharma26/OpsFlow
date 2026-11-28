-- OpsFlow Core Schema (Phase 02)
-- Flyway is the sole schema-evolution mechanism.

CREATE TABLE departments (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    manager_user_id UUID NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    role VARCHAR(32) NOT NULL CHECK (role IN ('REQUESTER', 'AGENT', 'MANAGER', 'ADMIN')),
    department_id UUID NULL REFERENCES departments (id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_users_email_lowercase CHECK (email = LOWER(email))
);

ALTER TABLE departments
    ADD CONSTRAINT fk_departments_manager
        FOREIGN KEY (manager_user_id) REFERENCES users (id);

CREATE TABLE request_categories (
    id UUID PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    name VARCHAR(120) NOT NULL,
    description TEXT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    requires_approval BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE request_key_counters (
    year INTEGER PRIMARY KEY,
    last_value BIGINT NOT NULL DEFAULT 0 CHECK (last_value >= 0)
);

CREATE TABLE service_requests (
    id UUID PRIMARY KEY,
    request_key VARCHAR(32) NOT NULL UNIQUE,
    title VARCHAR(160) NOT NULL,
    description TEXT NOT NULL,
    category_id UUID NOT NULL REFERENCES request_categories (id),
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    status VARCHAR(32) NOT NULL CHECK (status IN (
        'DRAFT',
        'SUBMITTED',
        'PENDING_APPROVAL',
        'APPROVED',
        'IN_PROGRESS',
        'WAITING_FOR_REQUESTER',
        'RESOLVED',
        'CLOSED',
        'REJECTED',
        'CANCELLED',
        'REOPENED'
    )),
    requester_id UUID NOT NULL REFERENCES users (id),
    assignee_id UUID NULL REFERENCES users (id),
    department_id UUID NULL REFERENCES departments (id),
    workflow_definition_id UUID NULL,
    workflow_version INTEGER NULL,
    sla_due_at TIMESTAMPTZ NULL,
    resolved_at TIMESTAMPTZ NULL,
    closed_at TIMESTAMPTZ NULL,
    resolution_summary TEXT NULL,
    version BIGINT NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT chk_service_requests_resolved_fields CHECK (
        status <> 'RESOLVED' OR (resolution_summary IS NOT NULL AND resolved_at IS NOT NULL)
    ),
    CONSTRAINT chk_service_requests_closed_fields CHECK (
        status <> 'CLOSED' OR closed_at IS NOT NULL
    )
);

CREATE INDEX idx_service_requests_requester_created
    ON service_requests (requester_id, created_at DESC);

CREATE INDEX idx_service_requests_assignee_status_priority
    ON service_requests (assignee_id, status, priority);

CREATE INDEX idx_service_requests_department_status_created
    ON service_requests (department_id, status, created_at DESC);

CREATE INDEX idx_service_requests_status_sla_due
    ON service_requests (status, sla_due_at);

CREATE TABLE request_comments (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL REFERENCES service_requests (id),
    author_id UUID NOT NULL REFERENCES users (id),
    body TEXT NOT NULL,
    visibility VARCHAR(32) NOT NULL CHECK (visibility IN ('REQUESTER_VISIBLE', 'INTERNAL')),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_request_comments_request_created
    ON request_comments (request_id, created_at ASC);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    actor_id UUID NULL REFERENCES users (id),
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id UUID NOT NULL,
    summary VARCHAR(500) NOT NULL,
    changes JSONB NULL,
    correlation_id VARCHAR(128) NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_audit_events_entity
    ON audit_events (entity_type, entity_id, created_at DESC);

CREATE INDEX idx_audit_events_created
    ON audit_events (created_at DESC);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    event_type VARCHAR(64) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id UUID NOT NULL,
    deduplication_key VARCHAR(255) NOT NULL UNIQUE,
    payload JSONB NOT NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN ('PENDING', 'PROCESSING', 'DELIVERED', 'FAILED')),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
    available_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ NULL,
    last_error_code VARCHAR(128) NULL
);

CREATE INDEX idx_outbox_events_status_available
    ON outbox_events (status, available_at);
