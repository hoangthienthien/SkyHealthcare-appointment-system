package net.codejava.medical.service.appointment;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.appointment.CompleteAppointmentRequest;
import net.codejava.medical.dto.appointment.CompleteAppointmentResponse;
import net.codejava.medical.entity.Appointment;
import net.codejava.medical.entity.MedicalRecord;
import net.codejava.medical.entity.TimeSlot;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.appointment.AppointmentRepository;
import net.codejava.medical.repository.medicalRecord.MedicalRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CompleteAppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    @Transactional
    public CompleteAppointmentResponse completeAppointment(
            Long appointmentId,
            CompleteAppointmentRequest request,
            String username
    ){
        String assignedDoctorUsername = appointmentRepository
                .findAssignedDoctorUsernameByAppointmentId(appointmentId)
                .orElseThrow(()-> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));

        if (!assignedDoctorUsername.equals(username)) {
            throw new AppException(ErrorCode.ACCESS_DENIED,
                    "Bạn không phải bác sĩ phụ trách lịch hẹn này"
            );
        }
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(()->  new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));

        if (!"CONFIRMED".equals(appointment.getStatus())) {
            throw new AppException(ErrorCode.APPOINTMENT_NOT_COMPLETABLE);
        }


        TimeSlot slot = appointment.getTimeSlot();
        Instant now = Instant.now();

        if ("CANCELLED".equals(slot.getStatus())
                || slot.getStartsAt().isAfter(now)) {
            throw new AppException(ErrorCode.APPOINTMENT_NOT_COMPLETABLE);
        }

        if (medicalRecordRepository.existsByAppointmentId(appointmentId)) {
            throw new AppException(
                    ErrorCode.APPOINTMENT_NOT_COMPLETABLE,
                    "Lịch hẹn này đã có hồ sơ khám."
            );
        }

        MedicalRecord medicalRecord = new MedicalRecord();
        medicalRecord.setAppointment(appointment);
        medicalRecord.setDiagnosis(request.diagnosis().strip());
        medicalRecord.setClinicalNotes(
                normalizeOptionalText(request.clinicalNotes())
        );
        medicalRecord.setTreatmentPlan(
                normalizeOptionalText(request.treatmentPlan())
        );
        medicalRecord.setRecordedAt(now);

        appointment.setStatus("COMPLETED");
        appointment.setUpdatedAt(now);

        MedicalRecord savedRecord = medicalRecordRepository.save(medicalRecord);

        return new CompleteAppointmentResponse(
                appointment.getId(),
                appointment.getAppointmentCode(),
                appointment.getStatus(),
                savedRecord.getId(),
                savedRecord.getDiagnosis(),
                savedRecord.getRecordedAt(),
                appointment.getUpdatedAt()
        );
    }

    // Bổ trợ
    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}
