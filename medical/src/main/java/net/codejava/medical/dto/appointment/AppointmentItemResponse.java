package net.codejava.medical.dto.appointment;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record AppointmentItemResponse(
        Long id,
        String appointmentCode,
        String status,
        String reason,
        BigDecimal consultationFee,
        Instant createdAt,
        Instant cancelledAt,
        Long timeSlotId,
        LocalDate slotDate,
        String session,
        Instant startsAt,
        Instant endsAt,
        Long doctorId,
        String doctorCode,
        String doctorName,
        String specialtyName
){
}
