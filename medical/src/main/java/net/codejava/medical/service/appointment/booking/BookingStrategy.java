package net.codejava.medical.service.appointment.booking;
import net.codejava.medical.dto.appointment.CreateAppointmentRequest;
import net.codejava.medical.dto.appointment.CreateAppointmentResponse;

public interface BookingStrategy {
    CreateAppointmentResponse book(
        CreateAppointmentRequest request,
        String username
    );
}



