INSERT INTO permissions (name, description)
VALUES (
           'appointment:complete',
           'Complete assigned appointments and record diagnosis'
       )
ON CONFLICT (name) DO NOTHING;

INSERT INTO roles_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.name = 'appointment:complete'
WHERE r.name = 'ROLE_DOCTOR'
ON CONFLICT (role_id, permission_id) DO NOTHING;
