package net.codejava.medical.dto.appointment;

import java.time.Instant;

public record CompleteAppointmentResponse(
        Long appointmentId,
        String appointmentCode,
        String status,
        Long medicalRecordId,
        String diagnosis,
        Instant recordedAt,
        Instant updatedAt
) {
}
