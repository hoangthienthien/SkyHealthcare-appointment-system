package net.codejava.medical.service.appointment;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.appointment.AppointmentDetailResponse;
import net.codejava.medical.dto.appointment.AppointmentItemResponse;
import net.codejava.medical.dto.appointment.AppointmentPageResponse;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.appointment.AppointmentRepository;
import net.codejava.medical.repository.patient.PatientRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PatientAppointmentService {
    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;

    /*
    Đối với API này thì chúng ta cần lưu ý nghiệp vụ như sau:
    - Tìm username chủ sở hữu của patient id
    - so sánh với username trong JWT hoặc kiểm tra ROLE_ADMIN
    */
    @Transactional(readOnly = true)
    public AppointmentPageResponse getPatientAppointments(
            Long patientId,
            int page,
            int size,
            Authentication authentication
    ){
        String ownerUsername = patientRepository
                .findOwnerUsernameById(patientId)
                .orElseThrow(() -> new AppException(ErrorCode.PATIENT_NOT_FOUND));

        Boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));

        if (!isAdmin && !ownerUsername.equals(authentication.getName())) {
            throw new AppException(
                    ErrorCode.ACCESS_DENIED,
                    "Bạn không có quyền xem lịch hẹn của bệnh nhân này."
            );
        }
        Page<AppointmentItemResponse> result =
                appointmentRepository.findHistoryByPatientId(
                        patientId,
                        PageRequest.of(page, size)
                );
        return new AppointmentPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public AppointmentDetailResponse getAppointmentDetail(
            Long appointmentId,
            Authentication authentication
    ){
        String ownerUsername = appointmentRepository.findOwnerUsernameByAppointmentId(appointmentId)
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        "ROLE_ADMIN".equals(authority.getAuthority()));
        if (!isAdmin && !ownerUsername.equals(authentication.getName())) {
            throw new AppException(
                    ErrorCode.ACCESS_DENIED,
                    "Bạn không có quyền xem lịch hẹn này."
            );
        }

        return appointmentRepository.findDetailById(appointmentId)
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));
    }
}
