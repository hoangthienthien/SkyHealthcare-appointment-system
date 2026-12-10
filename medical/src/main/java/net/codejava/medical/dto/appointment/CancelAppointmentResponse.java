package net.codejava.medical.dto.appointment;

import java.time.Instant;

public record CancelAppointmentResponse(
        Long id,
        String appointmentCode,
        Long timeSlotId,
        String status,
        Instant cancelledAt
) {
}
