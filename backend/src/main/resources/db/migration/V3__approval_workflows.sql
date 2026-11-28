-- OpsFlow Phase 05: Approval workflow definitions, stages, and request approval snapshots

CREATE TABLE workflow_definitions (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    category_id UUID NULL REFERENCES request_categories (id),
    version INTEGER NOT NULL CHECK (version > 0),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_by UUID NOT NULL REFERENCES users (id),
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_workflow_definitions_name_version UNIQUE (name, version)
);

CREATE TABLE workflow_stages (
    id UUID PRIMARY KEY,
    workflow_definition_id UUID NOT NULL REFERENCES workflow_definitions (id),
    stage_order INTEGER NOT NULL CHECK (stage_order >= 1),
    approver_role VARCHAR(32) NULL CHECK (approver_role IN ('MANAGER', 'ADMIN')),
    approver_user_id UUID NULL REFERENCES users (id),
    required BOOLEAN NOT NULL DEFAULT TRUE,
    CONSTRAINT uq_workflow_stages_def_order UNIQUE (workflow_definition_id, stage_order),
    CONSTRAINT chk_workflow_stages_approver_rule CHECK (
        approver_user_id IS NOT NULL OR approver_role IS NOT NULL
    )
);

CREATE TABLE request_approvals (
    id UUID PRIMARY KEY,
    request_id UUID NOT NULL REFERENCES service_requests (id),
    stage_order INTEGER NOT NULL CHECK (stage_order >= 1),
    approver_id UUID NOT NULL REFERENCES users (id),
    status VARCHAR(32) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'SKIPPED')),
    decision_comment TEXT NULL,
    decided_at TIMESTAMPTZ NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_request_approvals_request_stage UNIQUE (request_id, stage_order)
);

CREATE INDEX idx_request_approvals_approver_status
    ON request_approvals (approver_id, status);

ALTER TABLE service_requests
    ADD CONSTRAINT fk_service_requests_workflow_definition
        FOREIGN KEY (workflow_definition_id) REFERENCES workflow_definitions (id);
