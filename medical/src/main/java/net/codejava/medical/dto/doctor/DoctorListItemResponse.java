package net.codejava.medical.dto.doctor;

import java.math.BigDecimal;

public record DoctorListItemResponse(
        Long id,
        String doctorCode,
        String fullName,
        Long specialtyId,
        String specialtyCode,
        String specialtyName,
        Integer yearsOfExperience,
        BigDecimal consultationFee
) {

}