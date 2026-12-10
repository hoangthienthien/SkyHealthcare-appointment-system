package net.codejava.medical.service.slot;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.slot.TimeSlotItemResponse;
import net.codejava.medical.dto.slot.TimeSlotPageResponse;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.doctor.DoctorRepository;
import net.codejava.medical.repository.slot.TimeSlotRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
public class TimeSlotService {
    private final DoctorRepository doctorRepository;
    private final TimeSlotRepository timeSlotRepository;

    @Transactional(readOnly = true) //
    public TimeSlotPageResponse getDoctorSlots(
            Long doctorId,
            LocalDate date,
            String status,
            String sort,
            int page,
            int size
    ){
        if (!doctorRepository.existsByIdAndActiveTrue(doctorId)) {
            throw new AppException(ErrorCode.DOCTOR_NOT_FOUND);
        }

        Sort.Direction direction = Sort.Direction.fromString(sort);
        Sort sorting = Sort.by(direction, "startsAt")
                .and(Sort.by(direction, "id"));
        Pageable pageable = PageRequest.of(page, size, sorting);
        Page<TimeSlotItemResponse> result;
        if (status == null) {
            result = timeSlotRepository.findByDoctorAndDate(
                    doctorId,
                    date,
                    pageable
            );
        } else {
            result = timeSlotRepository.findByDoctorAndDateAndStatus(
                    doctorId,
                    date,
                    status,
                    pageable
            );
        }
        return new TimeSlotPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext()
        );
    }
}
