package net.codejava.medical.service.appointment.booking;

import jakarta.persistence.OptimisticLockException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(
        name = "app.booking.strategy",
        havingValue = "optimistic"
)
public class OptimisticBookingStrategy implements BookingStrategy {
    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TransactionTemplate transactionTemplate;

    @Value("${app.booking.optimistic.max-retries:10}")
    private int maxRetries;

    @Value("${app.booking.optimistic.base-backoff-ms:15}")
    private long baseBackoffMs;

    @Override
    public CreateAppointmentResponse book(
        CreateAppointmentRequest request,
        String username
    ){
        int maxAttempts = Math.max(1, maxRetries + 1);
        for (int attempt = 1; attempt <= maxAttempts; attempt++){
            try{
                //Mỗi lần thử mở 1 transaction mới hoàn toàn (tránh bẫy self - invocation)
                return transactionTemplate.execute(status -> bookOnce(request, username));
            }catch(ObjectOptimisticLockingFailureException | 
                OptimisticLockException ex){
                    if (attempt == maxAttempts){
                        log.warn(
                            "Optimistic lock exhausted after {} attempts for slotId={}, user={}",
                            attempt,
                            request.timeSlotId(),
                            username
                    );
                    throw ex;
                }
                sleepWithJitter(attempt);
            }
        }     
        
        throw new AppException(ErrorCode.CONCURRENT_MODIFICATION);
    }


    private CreateAppointmentResponse bookOnce(
        CreateAppointmentRequest request,
        String username
    ){
        Patient patient = patientRepository.findByUsername(username)
            .orElseThrow(() -> new AppException(ErrorCode.PATIENT_NOT_FOUND));
        
        TimeSlot slot = timeSlotRepository.findById(request.timeSlotId())
            .orElseThrow(() -> new AppException(ErrorCode.TIME_SLOT_NOT_FOUND));
        Doctor doctor = slot.getDoctor();
        Instant now = Instant.now();

        if (!"OPEN".equals(slot.getStatus()) 
            || !slot.getStartsAt().isAfter(now) 
            || !Boolean.TRUE.equals(doctor.getActive())){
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
    
        // Hibernate tự sinh: UPDATE time_slot SET booked_count = ?, version = version + 1 WHERE id = ? AND version = ?
        slot.setBookedCount(slot.getBookedCount() + 1);
        slot.setUpdatedAt(now);

        Appointment saved = appointmentRepository.save(appointment);
        timeSlotRepository.flush(); // Ép Hibernate đẩy câu lệnh UPDATE time_slot .... WHERE version = ?... xuống POSTGRESQL ngay lập tức. 
        //Nếu lệch version, PostgreSQL trả 0 rows → ném ObjectOptimisticLockingFailureException → rollback sạch cả INSERT appointment vừa chạy!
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

     private void sleepWithJitter(int attempt) {
        long maxDelay = Math.min(baseBackoffMs * attempt, 150L);
        long delayMs = ThreadLocalRandom.current().nextLong(5L, Math.max(6L, maxDelay + 1));
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new AppException(ErrorCode.CONCURRENT_MODIFICATION);
        }
    }
}


