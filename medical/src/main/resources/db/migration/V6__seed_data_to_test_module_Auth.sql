-- V6: Seed 3 development-only accounts for Postman testing.
-- IMPORTANT: Never apply this migration to production databases.
-- BCrypt hashes are supplied by the developer; verify them against the
-- intended plaintext passwords using BCryptPasswordEncoder.matches().
-- Requires V1 users, V2 roles, V3 user_roles, and V5 role seeds.

INSERT INTO users (email, password_hash, full_name, enabled)
VALUES
    ('admin@test.local',
     '$2a$12$zlpoKq7KDOmntgHxGTiqqeDsDB8hVShUQjFElYzsC7KMOhO/yxaNa',
     'Postman Test Admin', TRUE),
    ('patient@test.local',
     '$2a$12$T7vwOesxm49GVAF.KZVTE.JzfnI9sXPM8spqi04VjoBRgjWma07NO',
     'Postman Test Patient', TRUE),
    ('doctor@test.local',
     '$2a$12$me1UcRdpFPUDCLYc.yPILejPtfvoLTNAJJ60m10Td2i103KUEXFPu',
     'Postman Test Doctor', TRUE)
    ON CONFLICT (email) DO NOTHING;

-- Grant only the intended role to each test account.
-- Existing users with matching emails are not overwritten; inspect before use.
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM (VALUES
          ('admin@test.local', 'ROLE_ADMIN'),
          ('patient@test.local', 'ROLE_PATIENT'),
          ('doctor@test.local', 'ROLE_DOCTOR')
     ) AS assignments(email, role_name)
         JOIN users u ON u.email = assignments.email
         JOIN roles r ON r.name = assignments.role_name
    ON CONFLICT (user_id, role_id) DO NOTHING;

-- Fail migration rather than silently omit a role assignment when seed roles are missing.
DO $$
BEGIN
    IF (SELECT COUNT(*) FROM users WHERE email IN
                                         ('admin@test.local', 'patient@test.local', 'doctor@test.local')) <> 3
       OR (SELECT COUNT(*) FROM user_roles ur
           JOIN users u ON u.id = ur.user_id
           JOIN roles r ON r.id = ur.role_id
           WHERE (u.email, r.name) IN (
               ('admin@test.local', 'ROLE_ADMIN'),
               ('patient@test.local', 'ROLE_PATIENT'),
               ('doctor@test.local', 'ROLE_DOCTOR')
           )) <> 3 THEN
        RAISE EXCEPTION 'V6 test account seed incomplete: verify V5 roles and V1-V3 schema';
END IF;
END $$;
