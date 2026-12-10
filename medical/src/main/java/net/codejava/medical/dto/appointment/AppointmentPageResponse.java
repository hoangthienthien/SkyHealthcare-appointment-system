package net.codejava.medical.dto.appointment;

import java.util.List;

public record AppointmentPageResponse(
        List<AppointmentItemResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
}
