\set ON_ERROR_STOP on
BEGIN;
DO $$
DECLARE
    sample_appointment appointments%ROWTYPE;
    sample_record medical_records%ROWTYPE;
    sample_item prescription_items%ROWTYPE;
    sample_slot time_slot%ROWTYPE;
BEGIN
    SELECT * INTO STRICT sample_appointment FROM appointments WHERE status <> 'CANCELLED' LIMIT 1;
    SELECT * INTO STRICT sample_record FROM medical_records LIMIT 1;
    SELECT * INTO STRICT sample_item FROM prescription_items LIMIT 1;
    SELECT * INTO STRICT sample_slot FROM time_slot WHERE code = 'P3-CONCURRENCY-10';

    BEGIN
        INSERT INTO appointments (appointment_code, patient_id, time_slot_id, status, reason, consultation_fee)
        VALUES ('P1-CHECK-DUPLICATE', sample_appointment.patient_id, sample_appointment.time_slot_id,
            'CONFIRMED', 'Constraint check', 0);
        RAISE EXCEPTION 'Duplicate patient/slot was incorrectly accepted';
    EXCEPTION WHEN unique_violation THEN NULL;
    END;

    BEGIN
        INSERT INTO appointments (appointment_code, patient_id, time_slot_id, reason, consultation_fee)
        VALUES ('P1-CHECK-FK', -1, sample_slot.id, 'Constraint check', 0);
        RAISE EXCEPTION 'Appointment with missing patient was incorrectly accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL;
    END;

    BEGIN
        UPDATE time_slot SET booked_count = 11 WHERE id = sample_slot.id;
        RAISE EXCEPTION 'Over-capacity counter was incorrectly accepted';
    EXCEPTION WHEN check_violation THEN NULL;
    END;

    BEGIN
        UPDATE time_slot SET version = -1 WHERE id = sample_slot.id;
        RAISE EXCEPTION 'Negative version was incorrectly accepted';
    EXCEPTION WHEN check_violation THEN NULL;
    END;

    BEGIN
        UPDATE time_slot SET ends_at = starts_at WHERE id = sample_slot.id;
        RAISE EXCEPTION 'Invalid session hours were incorrectly accepted';
    EXCEPTION WHEN check_violation THEN NULL;
    END;

    BEGIN
        INSERT INTO time_slot (code, doctor_id, slot_date, session, starts_at, ends_at, max_capacity)
        VALUES ('P1-CHECK-SLOT', sample_slot.doctor_id, sample_slot.slot_date, sample_slot.session,
            sample_slot.starts_at, sample_slot.ends_at, 10);
        RAISE EXCEPTION 'Duplicate doctor session was incorrectly accepted';
    EXCEPTION WHEN unique_violation THEN NULL;
    END;

    BEGIN
        INSERT INTO medical_records (appointment_id, diagnosis)
        VALUES (sample_record.appointment_id, 'Constraint check');
        RAISE EXCEPTION 'Duplicate medical record was incorrectly accepted';
    EXCEPTION WHEN unique_violation THEN NULL;
    END;

    BEGIN
        INSERT INTO medical_records (appointment_id, diagnosis) VALUES (-1, 'Constraint check');
        RAISE EXCEPTION 'Orphan medical record was incorrectly accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL;
    END;

    BEGIN
        INSERT INTO prescription_items (medical_record_id, line_number, medicine_code,
            medicine_name, dosage, frequency, duration_days, quantity, unit, unit_price)
        VALUES (sample_item.medical_record_id, sample_item.line_number, 'CHECK',
            'Constraint check', '1', '1', 1, 1, 'unit', 0);
        RAISE EXCEPTION 'Duplicate prescription line was incorrectly accepted';
    EXCEPTION WHEN unique_violation THEN NULL;
    END;

    BEGIN
        INSERT INTO prescription_items (medical_record_id, line_number, medicine_code,
            medicine_name, dosage, frequency, duration_days, quantity, unit, unit_price)
        VALUES (-1, 1, 'CHECK', 'Constraint check', '1', '1', 1, 1, 'unit', 0);
        RAISE EXCEPTION 'Orphan prescription item was incorrectly accepted';
    EXCEPTION WHEN foreign_key_violation THEN NULL;
    END;

    RAISE NOTICE 'All 10 negative constraint tests passed.';
END $$;
ROLLBACK;
\echo 'Constraint tests rolled back. Identity sequences may have gaps, as expected in PostgreSQL.'
