-- V5: Example RBAC seed for Medical Backend.
-- Align permission names with @PreAuthorize / hasAuthority() before production use.
INSERT INTO roles(name, description) VALUES
  ('ROLE_ADMIN', 'System administrator'),
  ('ROLE_DOCTOR', 'Doctor'),
  ('ROLE_PATIENT', 'Patient')
ON CONFLICT (name) DO NOTHING;

INSERT INTO permissions(name, description) VALUES
  ('user:read', 'View user accounts'),
  ('user:manage', 'Manage user accounts'),
  ('doctor:read', 'View doctors'),
  ('doctor:manage', 'Manage doctors'),
  ('patient:read', 'View patient information subject to ownership checks'),
  ('patient:manage', 'Manage patient records subject to authorization'),
  ('slot:read', 'View available time slots'),
  ('slot:manage', 'Manage doctor time slots'),
  ('appointment:create', 'Create appointments'),
  ('appointment:read', 'Read appointments subject to ownership checks'),
  ('appointment:cancel', 'Cancel appointments subject to ownership checks'),
  ('appointment:manage', 'Manage appointments'),
  ('medical_record:read', 'Read medical records subject to care relationship checks'),                                             ('medical_record:write', 'Write medical records subject to care relationship checks')
ON CONFLICT (name) DO NOTHING;

-- Admin receives all defined permissions.
INSERT INTO roles_permissions(role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.name = 'ROLE_ADMIN'
    ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Doctor permission set. Access to specific records still requires object-level checks.
INSERT INTO roles_permissions(role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
    'doctor:read', 'patient:read', 'slot:read', 'slot:manage',
    'appointment:read', 'appointment:cancel',
    'medical_record:read', 'medical_record:write'
)
WHERE r.name = 'ROLE_DOCTOR'
    ON CONFLICT (role_id, permission_id) DO NOTHING;

-- Patient permission set. Access to own data must be checked in application code.
INSERT INTO roles_permissions(role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.name IN (
    'doctor:read', 'patient:read', 'slot:read',
    'appointment:create', 'appointment:read', 'appointment:cancel',
    'medical_record:read'
)
WHERE r.name = 'ROLE_PATIENT'
    ON CONFLICT (role_id, permission_id) DO NOTHING;
