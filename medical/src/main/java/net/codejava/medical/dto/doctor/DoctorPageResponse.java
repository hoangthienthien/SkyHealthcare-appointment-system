package net.codejava.medical.dto.doctor;

import java.util.List;

public record DoctorPageResponse(
        List<DoctorListItemResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
}
