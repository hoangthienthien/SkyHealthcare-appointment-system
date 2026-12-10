-- THỰC HIỆN SỬ DỤNG EXPLAIN ANALYZE CHO CÁC API TRONG HỆ THỐNG 
-- GET /api/appointments?status = …
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    a.id,
    a.appointment_code,
    p.id AS patient_id,
    p.patient_code,
    ts.id AS time_slot_id,
    ts.slot_date,
    ts.session,
    ts.starts_at,
    d.id AS doctor_id,
    d.doctor_code,
    a.status,
    a.created_at
FROM appointments AS a
JOIN patients AS p ON p.id = a.patient_id
JOIN time_slot AS ts ON ts.id = a.time_slot_id
JOIN doctors AS d ON d.id = ts.doctor_id
WHERE a.status = 'COMPLETED'
ORDER BY a.created_at DESC, a.id DESC
LIMIT 20 OFFSET 0;

EXPLAIN (ANALYZE, BUFFERS)
SELECT count(*)
FROM appointments
WHERE status = 'COMPLETED';

-- GET /api/patients/{id}/appointments
-- Query kiểm tra patient tồn tại và lấy username chủ sở hữu - service chạy trước khi lấy lịch sử 
EXPLAIN (ANALYZE, BUFFERS)
SELECT u.username
FROM patients AS p
JOIN users AS u ON u.id = p.user_id
WHERE p.id = 64763;
-- Query lấy 5 appointment của trang 0 - tương ứng DTO projection trong AppointmentRepository
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    a.id,
    a.appointment_code,
    a.status,
    a.reason,
    a.consultation_fee,
    a.created_at,
    a.cancelled_at,
    ts.id AS time_slot_id,
    ts.slot_date,
    ts.session,
    ts.starts_at,
    ts.ends_at,
    d.id AS doctor_id,
    d.doctor_code,
    u.full_name AS doctor_name,
    s.name AS specialty_name
FROM appointments AS a
JOIN time_slot AS ts ON ts.id = a.time_slot_id
JOIN doctors AS d ON d.id = ts.doctor_id
JOIN users AS u ON u.id = d.user_id
JOIN specialties AS s ON s.id = d.specialty_id
WHERE a.patient_id = 64763
ORDER BY a.created_at DESC, a.id DESC
LIMIT 5 OFFSET 0;

-- GET /api/patients/{id}/medical-records
-- kiểm tra patient và lấy username chủ sở hữu
EXPLAIN (ANALYZE, BUFFERS)
SELECT u.username
FROM patients AS p
JOIN users AS u ON u.id = p.user_id
WHERE p.id = 170416;
-- Lấy 5 bệnh án của trang đầu 
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    mr.id,
    a.id AS appointment_id,
    a.appointment_code,
    ts.slot_date,
    ts.session,
    d.id AS doctor_id,
    d.doctor_code,
    u.full_name AS doctor_name,
    s.name AS specialty_name,
    mr.diagnosis,
    mr.clinical_notes,
    mr.treatment_plan,
    mr.recorded_at
FROM medical_records AS mr
JOIN appointments AS a ON a.id = mr.appointment_id
JOIN time_slot AS ts ON ts.id = a.time_slot_id
JOIN doctors AS d ON d.id = ts.doctor_id
JOIN users AS u ON u.id = d.user_id
JOIN specialties AS s ON s.id = d.specialty_id
WHERE a.patient_id = 170416
ORDER BY mr.recorded_at DESC, mr.id DESC
LIMIT 5 OFFSET 0;

-- GET /api/doctors?page=0&size=20
-- query để lấy danh sách các bác sĩ đó 
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    d.id,
    d.doctor_code,
    u.full_name,
    s.id AS specialty_id,
    s.code AS specialty_code,
    s.name AS specialty_name,
    d.years_of_experience,
    d.consultation_fee
FROM doctors AS d
JOIN users AS u ON u.id = d.user_id
JOIN specialties AS s ON s.id = d.specialty_id
WHERE d.active = true
ORDER BY d.doctor_code ASC
LIMIT 20 OFFSET 0;

-- query COUNT để tính tổng số bác sĩ active 
EXPLAIN (ANALYZE, BUFFERS)
SELECT count(*)
FROM doctors AS d
WHERE d.active = true;

-- GET /api/appointments/{id}
-- Lấy username chủ sở hữu để service kiểm tra quyền
EXPLAIN (ANALYZE, BUFFERS)
SELECT u.username
FROM appointments AS a
JOIN patients AS p ON p.id = a.patient_id
JOIN users AS u ON u.id = p.user_id
WHERE a.id = 1;
-- Lấy dữ liệu chi tiết cho response DTO
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    a.id,
    a.appointment_code,
    a.status,
    a.reason,
    a.consultation_fee,
    a.created_at,
    a.updated_at,
    a.cancelled_at,
    p.id AS patient_id,
    p.patient_code,
    pu.full_name AS patient_name,
    ts.id AS time_slot_id,
    ts.code AS time_slot_code,
    ts.slot_date,
    ts.session,
    ts.starts_at,
    ts.ends_at,
    d.id AS doctor_id,
    d.doctor_code,
    du.full_name AS doctor_name,
    s.name AS specialty_name
FROM appointments AS a
JOIN patients AS p ON p.id = a.patient_id
JOIN users AS pu ON pu.id = p.user_id
JOIN time_slot AS ts ON ts.id = a.time_slot_id
JOIN doctors AS d ON d.id = ts.doctor_id
JOIN users AS du ON du.id = d.user_id
JOIN specialties AS s ON s.id = d.specialty_id
WHERE a.id = 1;

-- GET /api/doctors/{id}
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    d.id,
    d.doctor_code,
    u.full_name,
    s.id AS specialty_id,
    s.code AS specialty_code,
    s.name AS specialty_name,
    d.license_number,
    d.years_of_experience,
    d.consultation_fee,
    d.biography
FROM doctors AS d
JOIN users AS u ON u.id = d.user_id
JOIN specialties AS s ON s.id = d.specialty_id
WHERE d.id = 10
  AND d.active = true;

-- GET /api/doctors/{id}/slots
-- Query lấy trang
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    ts.id,
    ts.code,
    d.doctor_code,
    ts.slot_date,
    ts.session,
    ts.starts_at,
    ts.ends_at,
    ts.max_capacity,
    ts.booked_count,
    ts.status
FROM time_slot AS ts
JOIN doctors AS d ON d.id = ts.doctor_id
WHERE d.id = 16
  AND d.active = true
  AND ts.slot_date = DATE '2026-11-30'
ORDER BY ts.starts_at ASC, ts.id ASC
LIMIT 5 OFFSET 0;
-- Query COUNT 
EXPLAIN (ANALYZE, BUFFERS)
SELECT count(*)
FROM time_slot AS ts
JOIN doctors AS d ON d.id = ts.doctor_id
WHERE d.id = 16
  AND d.active = true
  AND ts.slot_date = DATE '2026-11-30';

-- GET /api/specialties
EXPLAIN (ANALYZE, BUFFERS)
SELECT
    s.id,
    s.code,
    s.name,
    s.description
FROM specialties AS s
ORDER BY s.name ASC, s.id ASC;