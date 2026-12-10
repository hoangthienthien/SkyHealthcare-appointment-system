package net.codejava.medical.dto.appointment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AppointmentDetailResponse(
        Long id,
        String appointmentCode,
        String status,
        String reason,
        BigDecimal consultationFee,
        Instant createdAt,
        Instant updatedAt,
        Instant cancelledAt,
        Long patientId,
        String patientCode,
        String patientName,
        Long timeSlotId,
        String timeSlotCode,
        LocalDate slotDate,
        String session,
        Instant startsAt,
        Instant endsAt,
        Long doctorId,
        String doctorCode,
        String doctorName,
        String specialtyName
) {
}
