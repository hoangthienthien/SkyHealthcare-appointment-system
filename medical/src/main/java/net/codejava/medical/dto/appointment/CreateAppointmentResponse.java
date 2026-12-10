package net.codejava.medical.dto.appointment;

import java.math.BigDecimal;
import java.time.Instant;

public record CreateAppointmentResponse(
        Long id,
        String appointmentCode,
        Long patientId,
        Long timeSlotId,
        String status,
        BigDecimal consultationFee,
        Instant createdAt
) {
}
