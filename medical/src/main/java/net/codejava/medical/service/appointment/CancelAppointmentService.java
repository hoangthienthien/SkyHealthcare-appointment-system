package net.codejava.medical.service.appointment;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.appointment.CancelAppointmentResponse;
import net.codejava.medical.entity.Appointment;
import net.codejava.medical.entity.TimeSlot;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.appointment.AppointmentRepository;
import net.codejava.medical.repository.patient.PatientRepository;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class CancelAppointmentService {
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;

    @Transactional
    public CancelAppointmentResponse cancelAppointment(
        Long appointmentId,
        Authentication authentication
    ){
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));

        Long patientId = appointment.getPatient().getId();
        String ownerUsername = patientRepository
                .findOwnerUsernameById(patientId)
                .orElseThrow(() -> new AppException(ErrorCode.PATIENT_NOT_FOUND));

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(authority ->
                        authority.getAuthority().equals("ROLE_ADMIN"));
        if (!isAdmin && !ownerUsername.equals(authentication.getName())) {
            throw new AppException(
                    ErrorCode.ACCESS_DENIED,
                    "Bạn không có quyền hủy lịch hẹn này"
                    );
        }

        TimeSlot slot = appointment.getTimeSlot();

        if ("CANCELLED".equals(appointment.getStatus())) {
            return new CancelAppointmentResponse(
                    appointment.getId(),
                    appointment.getAppointmentCode(),
                    slot.getId(),
                    appointment.getStatus(),
                    appointment.getCancelledAt()
            );
        }

        Instant now = Instant.now();
        boolean pendingOrConfirmed = "PENDING".equals(appointment.getStatus())
                || "CONFIRMED".equals(appointment.getStatus());
        if (!pendingOrConfirmed || !slot.getStartsAt().isAfter(now)) {
            throw new AppException(ErrorCode.APPOINTMENT_NOT_CANCELLABLE);
        }

        if (slot.getBookedCount() <= 0 ){
            throw new AppException(ErrorCode.SLOT_COUNTER_INCONSISTENT);
        }

        appointment.setStatus("CANCELLED");
        appointment.setCancelledAt(now);
        appointment.setUpdatedAt(now);

        slot.setBookedCount(slot.getBookedCount() - 1);
        slot.setUpdatedAt(now);

        return new CancelAppointmentResponse(
                appointment.getId(),
                appointment.getAppointmentCode(),
                slot.getId(),
                appointment.getStatus(),
                appointment.getCancelledAt()
        );
    }
}
