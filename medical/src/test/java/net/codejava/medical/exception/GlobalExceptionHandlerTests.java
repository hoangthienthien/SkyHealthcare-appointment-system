package net.codejava.medical.exception;

import jakarta.persistence.LockTimeoutException;
import jakarta.persistence.OptimisticLockException;
import net.codejava.medical.common.ApiResponse;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTests {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsDuplicateActiveAppointmentConstraintTo409() {
        var cve = new ConstraintViolationException(
                "duplicate key value",
                new SQLException("ERROR: duplicate key value violates unique constraint \"uq_appointments_patient_slot_not_cancelled\""),
                "uq_appointments_patient_slot_not_cancelled"
        );
        var ex = new DataIntegrityViolationException("could not execute statement", cve);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.APPOINTMENT_ALREADY_EXISTS.getCode(), response.getBody().code());
        assertFalse(response.getBody().message().contains("uq_appointments"));
    }

    @Test
    void mapsDuplicateMedicalRecordConstraintTo409() {
        var cve = new ConstraintViolationException(
                "duplicate key value",
                new SQLException("duplicate key"),
                "medical_records_appointment_id_key"
        );
        var ex = new DataIntegrityViolationException("could not execute statement", cve);

        ResponseEntity<ApiResponse<Void>> response = handler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.APPOINTMENT_NOT_COMPLETABLE.getCode(), response.getBody().code());
    }

    @Test
    void mapsSlotCapacityCheckConstraintToTimeSlotFull409() {
        var ex = new DataIntegrityViolationException(
                "ERROR: new row for relation \"time_slot\" violates check constraint \"chk_time_slot_capacity\""
        );

        ResponseEntity<ApiResponse<Void>> response = handler.handleDataIntegrityViolation(ex);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.TIME_SLOT_FULL.getCode(), response.getBody().code());
    }

    @Test
    void mapsOptimisticLockExceptionsTo409() {
        ResponseEntity<ApiResponse<Void>> springRes = handler.handleOptimisticLock(
                new ObjectOptimisticLockingFailureException("TimeSlot", 50001L)
        );
        ResponseEntity<ApiResponse<Void>> jpaRes = handler.handleOptimisticLock(
                new OptimisticLockException("stale version")
        );

        assertEquals(HttpStatus.CONFLICT, springRes.getStatusCode());
        assertEquals(ErrorCode.CONCURRENT_MODIFICATION.getCode(), springRes.getBody().code());
        assertEquals(HttpStatus.CONFLICT, jpaRes.getStatusCode());
        assertEquals(ErrorCode.CONCURRENT_MODIFICATION.getCode(), jpaRes.getBody().code());
    }

    @Test
    void mapsDeadlockAndLockTimeoutTo409() {
        ResponseEntity<ApiResponse<Void>> deadlockRes = handler.handlePessimisticLock(
                new DeadlockLoserDataAccessException("deadlock detected", new SQLException("deadlock", "40P01"))
        );
        ResponseEntity<ApiResponse<Void>> timeoutRes = handler.handlePessimisticLock(
                new LockTimeoutException("lock timeout")
        );

        assertEquals(HttpStatus.CONFLICT, deadlockRes.getStatusCode());
        assertEquals(ErrorCode.RESOURCE_LOCKED.getCode(), deadlockRes.getBody().code());
        assertEquals(HttpStatus.CONFLICT, timeoutRes.getStatusCode());
        assertEquals(ErrorCode.RESOURCE_LOCKED.getCode(), timeoutRes.getBody().code());
    }

    @Test
    void genericHandlerDoesNotLeakInternalExceptionMessage() {
        ResponseEntity<ApiResponse<Void>> response = handler.handleGeneric(
                new RuntimeException("sensitive SQL detail on table appointments")
        );

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(ErrorCode.UNKNOWN_ERROR.getCode(), response.getBody().code());
        assertEquals(ErrorCode.UNKNOWN_ERROR.getMessage(), response.getBody().message());
        assertFalse(response.getBody().message().contains("sensitive SQL"));
    }
}
