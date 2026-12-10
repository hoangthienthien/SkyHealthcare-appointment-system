package net.codejava.medical.service.appointment;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.appointment.AppointmentStatusItemResponse;
import net.codejava.medical.dto.appointment.AppointmentStatusPageResponse;
import net.codejava.medical.repository.appointment.AppointmentRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AppointmentStatusService {

    private final AppointmentRepository appointmentRepository;

    @Transactional(readOnly = true)
    public AppointmentStatusPageResponse getAppointmentsByStatus(
            String status,
            int page,
            int size
    ){
        Page<AppointmentStatusItemResponse> result =
                appointmentRepository.findByStatusForAdmin(
                        status,
                        PageRequest.of(page, size)
                );

        return new AppointmentStatusPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext()
        );
    }
}
