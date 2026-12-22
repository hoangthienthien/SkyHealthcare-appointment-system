param(
    [string]$Container = "medical_postgres_container",
    [string]$Database = "medical_db",
    [string]$DbUser = "admin"
)

$sql = @"
SELECT
    ts.id AS slot_id,
    ts.code,
    ts.max_capacity,
    ts.booked_count,
    ts.version,
    ts.status,
    COUNT(a.id) FILTER (WHERE a.status <> 'CANCELLED') AS actual_active_appointments,
    CASE
        WHEN COUNT(a.id) FILTER (WHERE a.status <> 'CANCELLED') > ts.max_capacity THEN 'OVERBOOKING!'
        WHEN COUNT(a.id) FILTER (WHERE a.status <> 'CANCELLED') <> ts.booked_count THEN 'LOST_UPDATE (COUNTER MISMATCH)!'
        WHEN ts.booked_count = ts.max_capacity THEN 'OK (EXACT 10/10)'
        ELSE 'UNDERBOOKED (' || ts.booked_count || '/' || ts.max_capacity || ')'
    END AS verdict
FROM time_slot ts
LEFT JOIN appointments a ON a.time_slot_id = ts.id
WHERE ts.code = 'P3-CONCURRENCY-10'
GROUP BY ts.id, ts.code, ts.max_capacity, ts.booked_count, ts.version, ts.status;
"@

docker exec -i $Container psql -U $DbUser -d $Database -v ON_ERROR_STOP=1 -c $sql
