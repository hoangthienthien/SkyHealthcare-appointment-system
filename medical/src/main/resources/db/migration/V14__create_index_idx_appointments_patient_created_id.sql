CREATE INDEX IF NOT EXISTS idx_appointments_patient_created_id
    ON appointments (
    patient_id,
    created_at DESC,
    id DESC
);