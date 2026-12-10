package net.codejava.medical.dto.medicalRecord;

import java.util.List;

public record MedicalRecordPageResponse(
        List<MedicalRecordItemResponse> items,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext
) {
}
