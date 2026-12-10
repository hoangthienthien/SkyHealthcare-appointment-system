-- Keep earlier migrations unchanged so existing Flyway checksums remain valid.
ALTER TABLE users ADD COLUMN username VARCHAR(50);

-- Give the development seed accounts explicit usernames. Other existing users
-- receive a unique identifier independent of their email and can rename it later.
UPDATE users
SET username = CASE email
    WHEN 'admin@test.local' THEN 'admin'
    WHEN 'patient@test.local' THEN 'patient'
    WHEN 'doctor@test.local' THEN 'doctor'
    ELSE 'user_' || id::text
END;

ALTER TABLE users
    ALTER COLUMN username SET NOT NULL,
    ADD CONSTRAINT uq_users_username UNIQUE (username),
    ADD CONSTRAINT chk_users_username_not_blank CHECK (username !~ '^[[:space:]]*$');
