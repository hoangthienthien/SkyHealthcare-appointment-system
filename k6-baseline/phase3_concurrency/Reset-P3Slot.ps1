param(
    [string]$Container = "medical_postgres_container",
    [string]$Database = "medical_db",
    [string]$DbUser = "admin"
)

$sql = @"
DELETE FROM appointments
WHERE time_slot_id = (SELECT id FROM time_slot WHERE code = 'P3-CONCURRENCY-10');

UPDATE time_slot
SET booked_count = 0,
    version = 0,
    status = 'OPEN',
    updated_at = CURRENT_TIMESTAMP
WHERE code = 'P3-CONCURRENCY-10';

SELECT id, code, max_capacity, booked_count, version, status
FROM time_slot
WHERE code = 'P3-CONCURRENCY-10';
"@

docker exec -i $Container psql -U $DbUser -d $Database -v ON_ERROR_STOP=1 -c $sql
