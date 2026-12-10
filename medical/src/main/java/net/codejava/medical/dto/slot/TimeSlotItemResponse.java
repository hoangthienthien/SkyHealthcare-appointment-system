package net.codejava.medical.dto.slot;

import java.time.Instant;
import java.time.LocalDate;

public record TimeSlotItemResponse(
        Long id,
        String code,
        String doctorCode,
        LocalDate slotDate,
        String session,
        Instant startsAt,
        Instant endsAt,
        Integer maxCapacity,
        Integer bookedCount,
        String status
) {
}
