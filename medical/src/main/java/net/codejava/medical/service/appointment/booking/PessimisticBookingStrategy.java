package net.codejava.medical.service.appointment.booking;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.appointment.CreateAppointmentRequest;
import net.codejava.medical.dto.appointment.CreateAppointmentResponse;
import net.codejava.medical.entity.Appointment;
import net.codejava.medical.entity.Doctor;
import net.codejava.medical.entity.Patient;
import net.codejava.medical.entity.TimeSlot;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.appointment.AppointmentRepository;
import net.codejava.medical.repository.patient.PatientRepository;
import net.codejava.medical.repository.slot.TimeSlotRepository;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
    name = "app.booking.strategy",
    havingValue = "pessimistic"
)
public class PessimisticBookingStrategy implements BookingStrategy{
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final EntityManager entityManager;

    @Override
    @Transactional
    public CreateAppointmentResponse book(
        CreateAppointmentRequest request,
        String username
    ){
        Patient patient = patientRepository.findByUsername(username)
            .orElseThrow(() -> new AppException(ErrorCode.PATIENT_NOT_FOUND));
        
        entityManager.createNativeQuery("SET LOCAL lock_timeout = '3000ms'").executeUpdate();
        
        TimeSlot slot = timeSlotRepository.findByIdForUpdate(request.timeSlotId())
            .orElseThrow(() -> new AppException(ErrorCode.TIME_SLOT_NOT_FOUND));
        
        Doctor doctor = slot.getDoctor();
        Instant now = Instant.now();

        if (!"OPEN".equals(slot.getStatus())
            || !slot.getStartsAt().isAfter(now)
            || !Boolean.TRUE.equals(doctor.getActive()))
            {
                throw new AppException(ErrorCode.TIME_SLOT_NOT_AVAILABLE);
            }
        
        if (appointmentRepository.existsActiveAppointment(patient.getId(), slot.getId())){
            throw new AppException(ErrorCode.APPOINTMENT_ALREADY_EXISTS);
        }

        if (slot.getBookedCount() >= slot.getMaxCapacity()){
            throw new AppException(ErrorCode.TIME_SLOT_FULL);
        }

        Appointment appointment = new Appointment();
        appointment.setAppointmentCode("APT-" + UUID.randomUUID());
        appointment.setPatient(patient);
        appointment.setTimeSlot(slot);
        appointment.setStatus("PENDING");
        appointment.setReason(request.reason().strip());
        appointment.setConsultationFee(doctor.getConsultationFee());
        appointment.setCancelledAt(null);
        appointment.setCreatedAt(now);
        appointment.setUpdatedAt(now);

        slot.setBookedCount(slot.getBookedCount() + 1);
        slot.setUpdatedAt(now);
        

        Appointment saved = appointmentRepository.save(appointment);

        return new CreateAppointmentResponse(
                saved.getId(),
                saved.getAppointmentCode(),
                patient.getId(),
                slot.getId(),
                saved.getStatus(),
                saved.getConsultationFee(),
                saved.getCreatedAt()
        );
    }
    
}
