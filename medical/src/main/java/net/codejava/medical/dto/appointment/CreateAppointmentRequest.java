package net.codejava.medical.dto.appointment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateAppointmentRequest(
        @NotNull(message = "timeSlotId không được thiếu")
        @Positive(message = "timeSlotId phải là số nguyên dương")
        Long timeSlotId,

        @NotBlank(message = "reason không được để trống")
        String reason

        //Không nhận patientId từ Client để người dùng không thể đặt lịch dưới danh tính bệnh nhân khác
) {
}
