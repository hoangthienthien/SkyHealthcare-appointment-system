package net.codejava.medical.dto.doctor;

import java.math.BigDecimal;

public record DoctorDetailResponse(
        Long id,
        String doctorCode,
        String fullName,
        Long specialtyId,
        String specialtyCode,
        String specialtyName,
        String licenseNumber,
        Integer yearsOfExperience,
        BigDecimal consultationFee,
        String biography
) {
}
