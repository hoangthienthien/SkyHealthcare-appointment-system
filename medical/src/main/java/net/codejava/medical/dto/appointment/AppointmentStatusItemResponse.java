package net.codejava.medical.dto.appointment;

import java.time.Instant;
import java.time.LocalDate;

public record AppointmentStatusItemResponse(
        Long id,
        String appointmentCode,
        Long patientId,
        String patientCode,
        Long timeSlotId,
        LocalDate slotDate,
        String session,
        Instant startsAt,
        Long doctorId,
        String doctorCode,
        String status,
        Instant createdAt
) {
}
