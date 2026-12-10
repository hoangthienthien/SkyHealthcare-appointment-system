package net.codejava.medical.dto.appointment;

import java.util.List;

public record AppointmentStatusPageResponse(
        List<AppointmentStatusItemResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
}
