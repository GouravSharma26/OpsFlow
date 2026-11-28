-- OpsFlow Phase 06: SLA policies, escalation tracking, and in-app notifications

ALTER TABLE service_requests
    ADD COLUMN sla_escalated_at TIMESTAMPTZ NULL;

CREATE TABLE sla_policies (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    priority VARCHAR(20) NOT NULL CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL')),
    target_resolution_minutes INTEGER NOT NULL CHECK (target_resolution_minutes > 0),
    escalate_after_minutes INTEGER NULL CHECK (escalate_after_minutes > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX uq_sla_policies_active_priority
    ON sla_policies (priority)
    WHERE active = TRUE;

CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    recipient_id UUID NOT NULL REFERENCES users (id),
    type VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    body TEXT NOT NULL,
    resource_type VARCHAR(64) NULL,
    resource_id UUID NULL,
    read_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX idx_notifications_recipient_created
    ON notifications (recipient_id, read_at, created_at DESC);

INSERT INTO sla_policies (id, name, priority, target_resolution_minutes, escalate_after_minutes, active, created_at, updated_at)
VALUES
    ('40000000-0000-0000-0000-000000000001', 'Low Priority SLA (72h)', 'LOW', 4320, 4320, TRUE, NOW(), NOW()),
    ('40000000-0000-0000-0000-000000000002', 'Medium Priority SLA (24h)', 'MEDIUM', 1440, 1440, TRUE, NOW(), NOW()),
    ('40000000-0000-0000-0000-000000000003', 'High Priority SLA (8h)', 'HIGH', 480, 480, TRUE, NOW(), NOW()),
    ('40000000-0000-0000-0000-000000000004', 'Critical Priority SLA (4h)', 'CRITICAL', 240, 240, TRUE, NOW(), NOW())
ON CONFLICT DO NOTHING;
