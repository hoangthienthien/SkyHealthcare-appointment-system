package net.codejava.medical.dto.appointment;

import jakarta.validation.constraints.NotBlank;

public record CompleteAppointmentRequest(
        @NotBlank(message = "diagnosis Không được để trống")
        String diagnosis,
        String clinicalNotes,
        String treatmentPlan
) {
}
