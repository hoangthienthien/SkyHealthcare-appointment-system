package net.codejava.medical.dto.medicalRecord;

import java.time.Instant;
import java.time.LocalDate;

public record MedicalRecordItemResponse(
        Long id,
        Long appointmentId,
        String appointmentCode,
        LocalDate slotDate,
        String session,
        Long doctorId,
        String doctorCode,
        String doctorName,
        String specialtyName,
        String diagnosis,
        String clinicalNotes,
        String treatmentPlan,
        Instant recordedAt
) {
}
