\set ON_ERROR_STOP on
\timing on
\echo 'Initial Phase 1 dataset checks (strict snapshot counts, not a post-load-test reset).'

SELECT 'specialties' AS table_name, count(*) AS actual_count, 6::bigint AS expected_count FROM specialties
UNION ALL SELECT 'patients', count(*), 200000 FROM patients
UNION ALL SELECT 'doctors', count(*), 50 FROM doctors
UNION ALL SELECT 'time_slot', count(*), 50001 FROM time_slot
UNION ALL SELECT 'appointments', count(*), 1000000 FROM appointments
UNION ALL SELECT 'medical_records', count(*), 700000 FROM medical_records
UNION ALL SELECT 'prescription_items', count(*), 1400000 FROM prescription_items;

DO $$
DECLARE
    result RECORD;
    failures TEXT[] := ARRAY[]::TEXT[];
BEGIN
    FOR result IN
        WITH counts AS (
            SELECT 'specialties' AS name, count(*) AS actual, 6::bigint AS expected FROM specialties
            UNION ALL SELECT 'patients', count(*), 200000 FROM patients
            UNION ALL SELECT 'doctors', count(*), 50 FROM doctors
            UNION ALL SELECT 'time_slot', count(*), 50001 FROM time_slot
            UNION ALL SELECT 'appointments', count(*), 1000000 FROM appointments
            UNION ALL SELECT 'medical_records', count(*), 700000 FROM medical_records
            UNION ALL SELECT 'prescription_items', count(*), 1400000 FROM prescription_items
        ), expected_states(status, expected) AS (
            VALUES ('COMPLETED', 700000::bigint), ('CANCELLED', 100000),
                   ('NO_SHOW', 50000), ('PENDING', 50000), ('CONFIRMED', 100000)
        ), states AS (
            SELECT status, count(*) AS actual FROM appointments GROUP BY status
        ), slot_totals AS (
            SELECT time_slot_id, count(*) FILTER (WHERE status <> 'CANCELLED') AS seats
            FROM appointments GROUP BY time_slot_id
        ), anchor AS (
            SELECT slot_date - 101 AS day FROM time_slot WHERE code = 'P3-CONCURRENCY-10'
        ), checks AS (
            SELECT 'row_counts' AS name, count(*) AS violations FROM counts WHERE actual <> expected
            UNION ALL SELECT 'appointment_state_counts', count(*)
                FROM expected_states e FULL JOIN states s USING (status)
                WHERE s.actual IS DISTINCT FROM e.expected
            UNION ALL SELECT 'patient_user_orphans', count(*) FROM patients p LEFT JOIN users u ON u.id = p.user_id WHERE u.id IS NULL
            UNION ALL SELECT 'doctor_user_orphans', count(*) FROM doctors d LEFT JOIN users u ON u.id = d.user_id WHERE u.id IS NULL
            UNION ALL SELECT 'doctor_specialty_orphans', count(*) FROM doctors d LEFT JOIN specialties s ON s.id = d.specialty_id WHERE s.id IS NULL
            UNION ALL SELECT 'slot_doctor_orphans', count(*) FROM time_slot ts LEFT JOIN doctors d ON d.id = ts.doctor_id WHERE d.id IS NULL
            UNION ALL SELECT 'appointment_patient_orphans', count(*) FROM appointments a LEFT JOIN patients p ON p.id = a.patient_id WHERE p.id IS NULL
            UNION ALL SELECT 'appointment_slot_orphans', count(*) FROM appointments a LEFT JOIN time_slot ts ON ts.id = a.time_slot_id WHERE ts.id IS NULL
            UNION ALL SELECT 'medical_record_orphans', count(*) FROM medical_records mr LEFT JOIN appointments a ON a.id = mr.appointment_id WHERE a.id IS NULL
            UNION ALL SELECT 'prescription_item_orphans', count(*) FROM prescription_items pi LEFT JOIN medical_records mr ON mr.id = pi.medical_record_id WHERE mr.id IS NULL
            UNION ALL SELECT 'duplicate_active_appointments', count(*) FROM (
                SELECT patient_id, time_slot_id FROM appointments WHERE status <> 'CANCELLED'
                GROUP BY patient_id, time_slot_id HAVING count(*) > 1
            ) duplicates
            UNION ALL SELECT 'duplicate_seed_appointments_including_cancelled', count(*) FROM (
                SELECT patient_id, time_slot_id FROM appointments
                GROUP BY patient_id, time_slot_id HAVING count(*) > 1
            ) duplicates
            UNION ALL SELECT 'simultaneous_patient_appointments', count(*) FROM (
                SELECT a.patient_id, ts.slot_date, ts.session
                FROM appointments a JOIN time_slot ts ON ts.id = a.time_slot_id
                WHERE a.status <> 'CANCELLED'
                GROUP BY a.patient_id, ts.slot_date, ts.session HAVING count(*) > 1
            ) conflicts
            UNION ALL SELECT 'duplicate_doctor_sessions', count(*) FROM (
                SELECT doctor_id, slot_date, session FROM time_slot
                GROUP BY doctor_id, slot_date, session HAVING count(*) > 1
            ) duplicates
            UNION ALL SELECT 'booked_count_mismatch', count(*) FROM time_slot ts
                LEFT JOIN slot_totals totals ON totals.time_slot_id = ts.id
                WHERE ts.booked_count <> COALESCE(totals.seats, 0)
            UNION ALL SELECT 'capacity_or_version_invalid', count(*) FROM time_slot
                WHERE booked_count < 0 OR booked_count > max_capacity OR max_capacity <= 0 OR version <> 0
            UNION ALL SELECT 'total_reserved_seats', CASE WHEN sum(booked_count) = 900000 THEN 0 ELSE 1 END FROM time_slot
            UNION ALL SELECT 'medical_records_for_uncompleted_visits', count(*)
                FROM medical_records mr JOIN appointments a ON a.id = mr.appointment_id WHERE a.status <> 'COMPLETED'
            UNION ALL SELECT 'completed_visits_without_record', count(*) FROM appointments a
                LEFT JOIN medical_records mr ON mr.appointment_id = a.id WHERE a.status = 'COMPLETED' AND mr.id IS NULL
            UNION ALL SELECT 'prescription_line_count', count(*) FROM (
                SELECT mr.id FROM medical_records mr LEFT JOIN prescription_items pi ON pi.medical_record_id = mr.id
                GROUP BY mr.id HAVING count(pi.id) <> 2
            ) invalid
            UNION ALL SELECT 'invalid_record_times', count(*) FROM medical_records mr
                JOIN appointments a ON a.id = mr.appointment_id JOIN time_slot ts ON ts.id = a.time_slot_id
                WHERE mr.recorded_at < ts.ends_at OR mr.recorded_at > CURRENT_TIMESTAMP
            UNION ALL SELECT 'invalid_appointment_times', count(*) FROM appointments a
                JOIN time_slot ts ON ts.id = a.time_slot_id
                WHERE a.created_at >= ts.starts_at OR a.updated_at < a.created_at
                    OR (a.status IN ('COMPLETED', 'NO_SHOW') AND ts.ends_at >= CURRENT_TIMESTAMP)
                    OR (a.status IN ('PENDING', 'CONFIRMED') AND ts.starts_at <= CURRENT_TIMESTAMP)
                    OR ((a.status = 'CANCELLED') <> (a.cancelled_at IS NOT NULL))
            UNION ALL SELECT 'invalid_seed_session_status', count(*) FROM time_slot ts CROSS JOIN anchor
                WHERE ts.code LIKE 'P1-S-%' AND (
                    (ts.slot_date < anchor.day AND ts.status <> 'CLOSED')
                    OR (ts.slot_date > anchor.day AND ts.status <> 'OPEN')
                    OR ts.slot_date = anchor.day)
            UNION ALL SELECT 'past_and_future_slot_distribution', CASE WHEN
                count(*) FILTER (WHERE ts.slot_date < anchor.day) = 40000
                AND count(*) FILTER (WHERE ts.slot_date > anchor.day) = 10000 THEN 0 ELSE 1 END
                FROM time_slot ts CROSS JOIN anchor WHERE ts.code LIKE 'P1-S-%'
            UNION ALL SELECT 'pediatric_patient_ages', count(*) FROM appointments a
                JOIN patients p ON p.id = a.patient_id JOIN time_slot ts ON ts.id = a.time_slot_id
                JOIN doctors d ON d.id = ts.doctor_id JOIN specialties s ON s.id = d.specialty_id
                WHERE s.code = 'PEDIATRICS' AND extract(year FROM age(ts.slot_date, p.date_of_birth)) >= 18
            UNION ALL SELECT 'patient_rbac', count(*) FROM patients p WHERE NOT EXISTS (
                SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                WHERE ur.user_id = p.user_id AND r.name = 'ROLE_PATIENT')
            UNION ALL SELECT 'doctor_rbac', count(*) FROM doctors d WHERE NOT EXISTS (
                SELECT 1 FROM user_roles ur JOIN roles r ON r.id = ur.role_id
                WHERE ur.user_id = d.user_id AND r.name = 'ROLE_DOCTOR')
            UNION ALL SELECT 'existing_seed_auth_accounts', count(*) FROM (
                VALUES ('admin', 'ROLE_ADMIN'), ('patient', 'ROLE_PATIENT'), ('doctor', 'ROLE_DOCTOR')
            ) AS required(username, role_name) WHERE NOT EXISTS (
                SELECT 1 FROM users u JOIN user_roles ur ON ur.user_id = u.id JOIN roles r ON r.id = ur.role_id
                WHERE u.username = required.username AND r.name = required.role_name AND u.enabled)
            UNION ALL SELECT 'invalid_user_role_links', count(*) FROM user_roles ur
                LEFT JOIN users u ON u.id = ur.user_id LEFT JOIN roles r ON r.id = ur.role_id
                WHERE u.id IS NULL OR r.id IS NULL
            UNION ALL SELECT 'invalid_role_permission_links', count(*) FROM roles_permissions rp
                LEFT JOIN roles r ON r.id = rp.role_id LEFT JOIN permissions p ON p.id = rp.permission_id
                WHERE r.id IS NULL OR p.id IS NULL
            UNION ALL SELECT 'invalid_refresh_token_links', count(*) FROM refresh_tokens rt
                LEFT JOIN users u ON u.id = rt.user_id WHERE u.id IS NULL
            UNION ALL SELECT 'required_permission_assignments', count(*) FROM (
                VALUES ('ROLE_ADMIN', 'user:manage'), ('ROLE_ADMIN', 'appointment:manage'),
                    ('ROLE_DOCTOR', 'medical_record:write'), ('ROLE_DOCTOR', 'appointment:read'),
                    ('ROLE_PATIENT', 'appointment:create'), ('ROLE_PATIENT', 'appointment:cancel')
            ) AS required(role_name, permission_name) WHERE NOT EXISTS (
                SELECT 1 FROM roles r JOIN roles_permissions rp ON rp.role_id = r.id
                JOIN permissions p ON p.id = rp.permission_id
                WHERE r.name = required.role_name AND p.name = required.permission_name)
            UNION ALL SELECT 'benchmark_account_count', CASE WHEN count(*) = 200048 THEN 0 ELSE 1 END
                FROM users WHERE email LIKE '%@phase1-benchmark.invalid'
            UNION ALL SELECT 'invalid_benchmark_credentials', count(*) FROM users
                WHERE email LIKE '%@phase1-benchmark.invalid' AND (
                    username IS NULL OR btrim(username) = '' OR username = email OR NOT enabled
                    OR password_hash <> '$2a$10$eTFw25xco5moKZalnmGWxOugirMP3KCW7wipRh9tXUkbh0QznGmPq')
            UNION ALL SELECT 'unvalidated_business_constraints', count(*) FROM pg_constraint con
                JOIN pg_class tbl ON tbl.oid = con.conrelid JOIN pg_namespace ns ON ns.oid = tbl.relnamespace
                WHERE ns.nspname = 'public' AND tbl.relname IN
                    ('specialties', 'patients', 'doctors', 'time_slot', 'appointments', 'medical_records', 'prescription_items')
                    AND NOT con.convalidated
            UNION ALL SELECT 'unexpected_performance_indexes', count(*) FROM pg_index idx
                JOIN pg_class tbl ON tbl.oid = idx.indrelid JOIN pg_namespace ns ON ns.oid = tbl.relnamespace
                WHERE ns.nspname = 'public' AND tbl.relname IN
                    ('specialties', 'patients', 'doctors', 'time_slot', 'appointments', 'medical_records', 'prescription_items')
                    AND NOT idx.indisunique
            UNION ALL SELECT 'concurrency_slot', CASE WHEN count(*) = 1 THEN 0 ELSE 1 END
                FROM time_slot WHERE code = 'P3-CONCURRENCY-10' AND max_capacity = 10
                    AND booked_count = 0 AND status = 'OPEN' AND version = 0 AND starts_at > CURRENT_TIMESTAMP
            UNION ALL SELECT 'concurrency_slot_appointments', count(*) FROM appointments a
                JOIN time_slot ts ON ts.id = a.time_slot_id WHERE ts.code = 'P3-CONCURRENCY-10'
        ) SELECT * FROM checks ORDER BY name
    LOOP
        RAISE NOTICE '%: violations=%', result.name, result.violations;
        IF result.violations <> 0 THEN
            failures := array_append(failures, result.name);
        END IF;
    END LOOP;
    IF cardinality(failures) > 0 THEN
        RAISE EXCEPTION 'Phase 1 verification failed: %', array_to_string(failures, ', ');
    END IF;
    RAISE NOTICE 'All Phase 1 dataset assertions passed.';
END $$;

SELECT status, count(*) AS appointment_count FROM appointments GROUP BY status ORDER BY status;
SELECT d.doctor_code, s.code AS specialty, count(a.id) AS appointments
FROM doctors d JOIN specialties s ON s.id = d.specialty_id
LEFT JOIN time_slot ts ON ts.doctor_id = d.id LEFT JOIN appointments a ON a.time_slot_id = ts.id
GROUP BY d.doctor_code, s.code ORDER BY d.doctor_code;
SELECT min(slot_date) AS first_day, max(slot_date) AS last_day FROM time_slot WHERE code LIKE 'P1-S-%';
SELECT id, code, doctor_id, starts_at, ends_at, max_capacity, booked_count, status, version
FROM time_slot WHERE code = 'P3-CONCURRENCY-10';
