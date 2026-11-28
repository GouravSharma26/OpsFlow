-- Local-only synthetic seed data. Never enabled in production profiles.
-- Synthetic demo password hash placeholder (will be wired to BCrypt in Phase 03):
-- Local demo accounts use example.invalid / opsflow.local synthetic domains only.

INSERT INTO departments (id, code, name, manager_user_id, active, created_at, updated_at)
VALUES
    ('10000000-0000-0000-0000-000000000001', 'IT', 'Information Technology', NULL, TRUE, NOW(), NOW()),
    ('10000000-0000-0000-0000-000000000002', 'FACILITIES', 'Workplace Facilities', NULL, TRUE, NOW(), NOW()),
    ('10000000-0000-0000-0000-000000000003', 'FINANCE_OPS', 'Finance Operations', NULL, TRUE, NOW(), NOW())
ON CONFLICT (code) DO NOTHING;

INSERT INTO users (id, email, password_hash, display_name, role, department_id, active, created_at, updated_at)
VALUES
    ('20000000-0000-0000-0000-000000000001', 'requester@opsflow.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5L0w1L0w1L0w1L0w1L0w1L0w1L0w2', 'Avery Requester', 'REQUESTER', '10000000-0000-0000-0000-000000000001', TRUE, NOW(), NOW()),
    ('20000000-0000-0000-0000-000000000002', 'agent@opsflow.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5L0w1L0w1L0w1L0w1L0w1L0w1L0w2', 'Jordan Agent', 'AGENT', '10000000-0000-0000-0000-000000000001', TRUE, NOW(), NOW()),
    ('20000000-0000-0000-0000-000000000003', 'manager@opsflow.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5L0w1L0w1L0w1L0w1L0w1L0w1L0w2', 'Morgan Manager', 'MANAGER', '10000000-0000-0000-0000-000000000001', TRUE, NOW(), NOW()),
    ('20000000-0000-0000-0000-000000000004', 'admin@opsflow.local', '$2a$10$7EqJtq98hPqEX7fNZaFWoOhi5L0w1L0w1L0w1L0w1L0w1L0w1L0w2', 'Casey Admin', 'ADMIN', NULL, TRUE, NOW(), NOW())
ON CONFLICT (email) DO NOTHING;

UPDATE departments
SET manager_user_id = '20000000-0000-0000-0000-000000000003'
WHERE id = '10000000-0000-0000-0000-000000000001'
  AND manager_user_id IS NULL;

INSERT INTO request_categories (id, code, name, description, active, requires_approval, created_at, updated_at)
VALUES
    ('30000000-0000-0000-0000-000000000001', 'IT_ACCESS', 'IT Access', 'System, VPN, and application access requests.', TRUE, TRUE, NOW(), NOW()),
    ('30000000-0000-0000-0000-000000000002', 'EQUIPMENT', 'Equipment', 'Laptops, monitors, and hardware replacements.', TRUE, TRUE, NOW(), NOW()),
    ('30000000-0000-0000-0000-000000000003', 'FACILITIES', 'Facilities', 'Workspace maintenance, badges, and seating.', TRUE, FALSE, NOW(), NOW()),
    ('30000000-0000-0000-0000-000000000004', 'FINANCE_OPS', 'Finance Operations', 'Expense and procurement support.', TRUE, TRUE, NOW(), NOW()),
    ('30000000-0000-0000-0000-000000000005', 'GENERAL_SUPPORT', 'General Support', 'General internal service requests.', TRUE, FALSE, NOW(), NOW())
ON CONFLICT (code) DO NOTHING;
