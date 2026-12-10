package net.codejava.medical.service.medicalRecord;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.medicalRecord.MedicalRecordItemResponse;
import net.codejava.medical.dto.medicalRecord.MedicalRecordPageResponse;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.medicalRecord.MedicalRecordRepository;
import net.codejava.medical.repository.patient.PatientRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PatientMedicalRecordService {
    private final PatientRepository patientRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    @Transactional(readOnly=true)
    public MedicalRecordPageResponse getPatientMedicalRecords(
            Long patientId,
            int page,
            int size,
            Authentication authentication
    ){
        String ownerUsername = patientRepository.findOwnerUsernameById(patientId)
                .orElseThrow(() -> new AppException(ErrorCode.PATIENT_NOT_FOUND));
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority()));

        if (!isAdmin && !ownerUsername.equals(authentication.getName())){
            throw new AppException(
                    ErrorCode.ACCESS_DENIED,
                    "Bạn không có quyền xem bệnh án của bệnh nhân này"
            );
        }
        Page<MedicalRecordItemResponse> result = medicalRecordRepository.findHistoryByPatientId(
                patientId,
                PageRequest.of(page, size)
        );
        return new MedicalRecordPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext()
        );
    }
}
