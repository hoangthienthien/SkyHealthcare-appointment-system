CREATE INDEX IF NOT EXISTS idx_appointments_status_created_id
ON appointments (
    status,
    created_at DESC,
    id DESC
);