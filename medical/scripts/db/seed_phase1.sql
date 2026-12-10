\set ON_ERROR_STOP on
\timing on
\if :{?anchor_date}
\else
    \set anchor_date ''
\endif

BEGIN;
SET LOCAL TIME ZONE 'Asia/Bangkok';
SET LOCAL work_mem = '64MB';
-- Serialize this seed script only; booking APIs are intentionally not locked here.
SELECT pg_advisory_xact_lock(731031, 1);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM flyway_schema_history WHERE version = '11' AND success) THEN
        RAISE EXCEPTION 'Run application Flyway migrations through V11 before seeding';
    END IF;
    IF (SELECT count(*) FROM specialties) <> 6
        OR (SELECT count(*) FROM specialties WHERE code IN
            ('GENERAL', 'CARDIOLOGY', 'DERMATOLOGY', 'PEDIATRICS', 'ENT', 'ORTHOPEDICS')) <> 6 THEN
        RAISE EXCEPTION 'Expected the six V11 specialties; existing data was not changed';
    END IF;
END $$;

CREATE TEMP TABLE _p1_config ON COMMIT DROP AS
SELECT COALESCE(
        (SELECT slot_date - 101 FROM time_slot WHERE code = 'P3-CONCURRENCY-10'),
        NULLIF(:'anchor_date', '')::date,
        (CURRENT_TIMESTAMP AT TIME ZONE 'Asia/Bangkok')::date
    ) AS anchor_date,
    NOT EXISTS (SELECT 1 FROM time_slot WHERE code = 'P3-CONCURRENCY-10') AS seed_needed,
    NULLIF(:'anchor_date', '')::date AS requested_date;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM _p1_config WHERE requested_date IS NOT NULL AND requested_date <> anchor_date) THEN
        RAISE EXCEPTION 'Dataset already exists with another anchor date; no data was changed';
    END IF;
    IF (SELECT seed_needed FROM _p1_config) THEN
        IF EXISTS (SELECT 1 FROM patients) OR EXISTS (SELECT 1 FROM doctors)
            OR EXISTS (SELECT 1 FROM time_slot) OR EXISTS (SELECT 1 FROM appointments)
            OR EXISTS (SELECT 1 FROM medical_records) OR EXISTS (SELECT 1 FROM prescription_items) THEN
            RAISE EXCEPTION 'Business tables must be empty for first seed; no DELETE/TRUNCATE is performed';
        END IF;
        IF EXISTS (SELECT 1 FROM users WHERE username LIKE 'p1\_patient\_%' ESCAPE '\'
            OR username LIKE 'p1\_doctor\_%' ESCAPE '\'
            OR email LIKE '%@phase1-benchmark.invalid') THEN
            RAISE EXCEPTION 'Reserved benchmark account namespace is already in use';
        END IF;
        IF (SELECT count(*) FROM users u JOIN user_roles ur ON ur.user_id = u.id
            JOIN roles r ON r.id = ur.role_id
            WHERE (u.username, u.email, r.name) IN (
                ('patient', 'patient@test.local', 'ROLE_PATIENT'),
                ('doctor', 'doctor@test.local', 'ROLE_DOCTOR'))) <> 2 THEN
            RAISE EXCEPTION 'Expected existing patient/doctor accounts and roles from V6/V7; no accounts were overwritten';
        END IF;
    END IF;
END $$;

SELECT seed_needed FROM _p1_config \gset p1_
\if :p1_seed_needed
    \echo 'Creating Phase 1 dataset. Existing Auth rows are snapshotted and preserved.'

CREATE TEMP TABLE _p1_original_users ON COMMIT DROP AS SELECT * FROM users;
CREATE TEMP TABLE _p1_original_roles ON COMMIT DROP AS SELECT * FROM roles;
CREATE TEMP TABLE _p1_original_permissions ON COMMIT DROP AS SELECT * FROM permissions;
CREATE TEMP TABLE _p1_original_role_permissions ON COMMIT DROP AS SELECT * FROM roles_permissions;
CREATE TEMP TABLE _p1_original_user_roles ON COMMIT DROP AS SELECT * FROM user_roles;
CREATE TEMP TABLE _p1_original_refresh_tokens ON COMMIT DROP AS SELECT * FROM refresh_tokens;

-- A single precomputed BCrypt cost-10 hash is reused for synthetic accounts.
-- Plaintext: Phase1Bench!2026. This does not alter passwords of existing users.
INSERT INTO users (username, email, password_hash, full_name, enabled, created_at, updated_at)
SELECT 'p1_patient_' || lpad(n::text, 6, '0'),
       'patient-' || lpad(n::text, 6, '0') || '@phase1-benchmark.invalid',
       '$2a$10$eTFw25xco5moKZalnmGWxOugirMP3KCW7wipRh9tXUkbh0QznGmPq',
       'Benchmark Patient ' || lpad(n::text, 6, '0'), TRUE,
       c.anchor_date - INTERVAL '450 days', c.anchor_date - INTERVAL '450 days'
FROM generate_series(2, 200000) AS g(n) CROSS JOIN _p1_config c
UNION ALL
SELECT 'p1_doctor_' || lpad(n::text, 3, '0'),
       'doctor-' || lpad(n::text, 3, '0') || '@phase1-benchmark.invalid',
       '$2a$10$eTFw25xco5moKZalnmGWxOugirMP3KCW7wipRh9tXUkbh0QznGmPq',
       'Benchmark Doctor ' || lpad(n::text, 3, '0'), TRUE,
       c.anchor_date - INTERVAL '450 days', c.anchor_date - INTERVAL '450 days'
FROM generate_series(2, 50) AS g(n) CROSS JOIN _p1_config c;

INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u JOIN roles r ON
    (r.name = 'ROLE_PATIENT' AND u.username LIKE 'p1\_patient\_%' ESCAPE '\')
    OR (r.name = 'ROLE_DOCTOR' AND u.username LIKE 'p1\_doctor\_%' ESCAPE '\');

INSERT INTO patients (patient_code, user_id, date_of_birth, gender, address, created_at, updated_at)
SELECT 'P1-P-' || lpad(n::text, 6, '0'), u.id,
       (c.anchor_date - make_interval(years => CASE WHEN n <= 40000 THEN 5 + n % 12 ELSE 18 + n % 68 END)
            - make_interval(days => n % 300))::date,
       (ARRAY['MALE', 'FEMALE', 'OTHER', 'UNKNOWN'])[1 + n % 4],
       'Synthetic district ' || (1 + n % 30) || ', region ' || (1 + n % 6),
       c.anchor_date - INTERVAL '450 days', c.anchor_date - INTERVAL '450 days'
FROM generate_series(1, 200000) AS g(n) CROSS JOIN _p1_config c
JOIN users u ON u.username = CASE WHEN n = 1 THEN 'patient' ELSE 'p1_patient_' || lpad(n::text, 6, '0') END;

INSERT INTO doctors (doctor_code, user_id, specialty_id, license_number,
    years_of_experience, consultation_fee, biography, created_at, updated_at)
SELECT 'P1-D-' || lpad(n::text, 3, '0'), u.id, s.id,
       'P1-LICENSE-' || lpad(n::text, 3, '0'), 3 + n % 28,
       100000 + (n % 8) * 50000,
       'Synthetic benchmark doctor; specialty ' || s.code,
       c.anchor_date - INTERVAL '450 days', c.anchor_date - INTERVAL '450 days'
FROM generate_series(1, 50) AS g(n) CROSS JOIN _p1_config c
JOIN users u ON u.username = CASE WHEN n = 1 THEN 'doctor' ELSE 'p1_doctor_' || lpad(n::text, 3, '0') END
JOIN specialties s ON s.code = (ARRAY['GENERAL', 'CARDIOLOGY', 'DERMATOLOGY', 'PEDIATRICS', 'ENT', 'ORTHOPEDICS'])[1 + (n - 1) % 6];

-- 400 past days + 100 future days, skipping anchor day to avoid partially
-- elapsed sessions. Fifty doctors x two sessions x 500 days = 50,000 slots.
CREATE TEMP TABLE _p1_slot_plan ON COMMIT DROP AS
WITH schedule AS (
    SELECT day_no, doctor_no, session_no,
        day_no * 100 + session_no * 50 + doctor_no AS slot_no,
        c.anchor_date + CASE WHEN day_no < 400 THEN day_no - 400 ELSE day_no - 399 END AS slot_date,
        d.id AS doctor_id, d.consultation_fee, s.code AS specialty_code,
        CASE WHEN doctor_no <= 10 THEN 25 ELSE 15 END AS completed_base
    FROM generate_series(0, 499) AS days(day_no)
    CROSS JOIN generate_series(1, 50) AS docs(doctor_no)
    CROSS JOIN generate_series(0, 1) AS sessions(session_no)
    CROSS JOIN _p1_config c
    JOIN doctors d ON d.doctor_code = 'P1-D-' || lpad(doctor_no::text, 3, '0')
    JOIN specialties s ON s.id = d.specialty_id
)
SELECT *, 'P1-S-' || lpad(slot_no::text, 5, '0') AS code,
    CASE WHEN session_no = 0 THEN 'AM' ELSE 'PM' END AS session,
    (slot_date + CASE WHEN session_no = 0 THEN TIME '08:00' ELSE TIME '13:00' END)
        AT TIME ZONE 'Asia/Bangkok' AS starts_at,
    (slot_date + CASE WHEN session_no = 0 THEN TIME '12:00' ELSE TIME '17:00' END)
        AT TIME ZONE 'Asia/Bangkok' AS ends_at,
    CASE WHEN day_no < 400 THEN
        CASE WHEN doctor_no <= 10 THEN 28 + (day_no + session_no) % 3 ELSE 20 + (day_no % 3) * 5 END
        ELSE CASE WHEN doctor_no <= 10 THEN (ARRAY[25, 28, 30])[1 + (day_no + session_no) % 3]
            ELSE 20 + (day_no % 3) * 5 END END AS max_capacity,
    CASE WHEN day_no < 400 THEN completed_base + CASE WHEN session_no = 0 THEN 1 ELSE 0 END ELSE 0 END AS completed_count,
    CASE WHEN day_no < 400 THEN 1 + CASE WHEN day_no % 2 = 0 AND session_no = 0 THEN 1 ELSE 0 END ELSE 0 END AS no_show_count,
    CASE WHEN day_no < 400 THEN completed_base + 3 + CASE WHEN day_no % 2 = 0 AND session_no = 0 THEN 5 ELSE 0 END
        ELSE CASE WHEN doctor_no <= 10 THEN 25 ELSE 12 + session_no END END AS total_appointments
FROM schedule;

INSERT INTO time_slot (code, doctor_id, slot_date, session, starts_at, ends_at,
    max_capacity, booked_count, status, version, created_at, updated_at)
SELECT p.code, p.doctor_id, p.slot_date, p.session, p.starts_at, p.ends_at,
    p.max_capacity, 0, CASE WHEN p.day_no < 400 THEN 'CLOSED' ELSE 'OPEN' END, 0,
    c.anchor_date - INTERVAL '450 days', c.anchor_date - INTERVAL '450 days'
FROM _p1_slot_plan p CROSS JOIN _p1_config c;

CREATE TEMP TABLE _p1_slot_map ON COMMIT DROP AS
SELECT p.*, ts.id AS time_slot_id FROM _p1_slot_plan p JOIN time_slot ts ON ts.code = p.code;
ANALYZE _p1_slot_map;

-- Within a session, doctor blocks have 40 positions (maximum used: 33).
-- Rotation + multiplication by 7919 is injective modulo each patient pool,
-- so no patient receives simultaneous appointments with different doctors.
-- Pediatrics uses the 40k child pool; other specialties use the 160k adult pool.
INSERT INTO appointments (appointment_code, patient_id, time_slot_id, status,
    reason, consultation_fee, cancelled_at, created_at, updated_at)
SELECT 'P1-A-' || lpad(m.slot_no::text, 5, '0') || '-' || lpad(pos::text, 2, '0'),
    p.id, m.time_slot_id, state.status,
    'Synthetic ' || m.specialty_code || ' visit, complaint group ' || (1 + pos % 7),
    m.consultation_fee,
    CASE WHEN state.status = 'CANCELLED' THEN m.starts_at - INTERVAL '2 hours' END,
    m.starts_at - make_interval(days => 1 + pos % 14, hours => m.doctor_no % 6),
    CASE WHEN state.status = 'CANCELLED' THEN m.starts_at - INTERVAL '2 hours'
         WHEN m.day_no < 400 THEN m.ends_at + make_interval(mins => pos % 30)
         ELSE m.starts_at - make_interval(days => 1 + pos % 14, hours => m.doctor_no % 6) + INTERVAL '15 minutes' END
FROM _p1_slot_map m
CROSS JOIN LATERAL generate_series(1, m.total_appointments) AS positions(pos)
CROSS JOIN LATERAL (
    SELECT CASE WHEN m.day_no < 400 THEN
        CASE WHEN pos <= m.completed_count THEN 'COMPLETED'
             WHEN pos <= m.completed_count + m.no_show_count THEN 'NO_SHOW'
             ELSE 'CANCELLED' END
        ELSE CASE WHEN pos <= 5 THEN 'PENDING' ELSE 'CONFIRMED' END END AS status
) state
JOIN patients p ON p.patient_code = 'P1-P-' || lpad((
    CASE WHEN m.specialty_code = 'PEDIATRICS' THEN 1 ELSE 40001 END
    + ((((m.day_no * 2 + m.session_no)::bigint * 613 + (m.doctor_no - 1) * 40 + pos - 1) * 7919)
        % CASE WHEN m.specialty_code = 'PEDIATRICS' THEN 40000 ELSE 160000 END)
    )::text, 6, '0');

UPDATE time_slot ts SET booked_count = counts.seats
FROM (
    SELECT time_slot_id, count(*)::integer AS seats
    FROM appointments WHERE status <> 'CANCELLED' GROUP BY time_slot_id
) counts WHERE ts.id = counts.time_slot_id;

INSERT INTO medical_records (appointment_id, diagnosis, clinical_notes, treatment_plan, recorded_at)
SELECT a.id, 'Synthetic ' || s.code || ' diagnosis group ' || (1 + a.id % 12),
    'Generated clinical history for query benchmarks; not medical advice.',
    'Synthetic treatment plan ' || (1 + a.id % 8), ts.ends_at + INTERVAL '45 minutes'
FROM appointments a JOIN time_slot ts ON ts.id = a.time_slot_id
JOIN doctors d ON d.id = ts.doctor_id JOIN specialties s ON s.id = d.specialty_id
WHERE a.status = 'COMPLETED';

INSERT INTO prescription_items (medical_record_id, line_number, medicine_code,
    medicine_name, dosage, frequency, duration_days, quantity, unit, unit_price, directions)
SELECT mr.id, line::smallint, 'BENCH-MED-' || lpad((1 + (mr.id + line) % 20)::text, 2, '0'),
    'Synthetic medicine ' || (1 + (mr.id + line) % 20), '1 synthetic unit', '2 times per day',
    (3 + mr.id % 12)::smallint, (3 + mr.id % 12)::integer * 2,
    'tablet', 1000 + (mr.id % 50) * 500,
    'Fictional benchmark item; not a real prescription.'
FROM medical_records mr CROSS JOIN generate_series(1, 2) AS lines(line);

INSERT INTO time_slot (code, doctor_id, slot_date, session, starts_at, ends_at,
    max_capacity, booked_count, status, version, created_at, updated_at)
SELECT 'P3-CONCURRENCY-10', d.id, c.anchor_date + 101, 'AM',
    ((c.anchor_date + 101) + TIME '08:00') AT TIME ZONE 'Asia/Bangkok',
    ((c.anchor_date + 101) + TIME '12:00') AT TIME ZONE 'Asia/Bangkok',
    10, 0, 'OPEN', 0, c.anchor_date - INTERVAL '450 days', c.anchor_date - INTERVAL '450 days'
FROM _p1_config c JOIN doctors d ON d.doctor_code = 'P1-D-001';

-- Check preserved Auth data, including passwords, roles and issued tokens.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM _p1_original_users old LEFT JOIN users u ON u.id = old.id
        WHERE to_jsonb(old) IS DISTINCT FROM to_jsonb(u)) THEN
        RAISE EXCEPTION 'Existing users changed; rolling back seed';
    END IF;
    IF EXISTS (SELECT * FROM _p1_original_roles EXCEPT SELECT * FROM roles)
        OR EXISTS (SELECT * FROM roles EXCEPT SELECT * FROM _p1_original_roles)
        OR EXISTS (SELECT * FROM _p1_original_permissions EXCEPT SELECT * FROM permissions)
        OR EXISTS (SELECT * FROM permissions EXCEPT SELECT * FROM _p1_original_permissions)
        OR EXISTS (SELECT * FROM _p1_original_role_permissions EXCEPT SELECT * FROM roles_permissions)
        OR EXISTS (SELECT * FROM roles_permissions EXCEPT SELECT * FROM _p1_original_role_permissions)
        OR EXISTS (SELECT * FROM _p1_original_user_roles EXCEPT SELECT * FROM user_roles)
        OR EXISTS (SELECT * FROM _p1_original_refresh_tokens EXCEPT SELECT * FROM refresh_tokens)
        OR EXISTS (SELECT * FROM refresh_tokens EXCEPT SELECT * FROM _p1_original_refresh_tokens) THEN
        RAISE EXCEPTION 'Existing Auth roles/permissions/tokens changed; rolling back seed';
    END IF;
    IF (SELECT count(*) FROM users) <> (SELECT count(*) + 200048 FROM _p1_original_users)
        OR (SELECT count(*) FROM user_roles) <> (SELECT count(*) + 200048 FROM _p1_original_user_roles) THEN
        RAISE EXCEPTION 'Unexpected number of new Auth accounts/role assignments';
    END IF;
END $$;

\else
    \echo 'Dataset marker exists: no INSERT/UPDATE is performed; verifying existing dataset.'
\endif

-- Refresh planner statistics only. No persistent performance indexes are added.
ANALYZE users;
ANALYZE user_roles;
ANALYZE specialties;
ANALYZE patients;
ANALYZE doctors;
ANALYZE time_slot;
ANALYZE appointments;
ANALYZE medical_records;
ANALYZE prescription_items;

-- Any failed assertion aborts this same transaction. The marker is committed
-- together with the entire dataset, never before it.
\ir verify_phase1.sql
COMMIT;
\echo 'Phase 1 dataset committed successfully.'
