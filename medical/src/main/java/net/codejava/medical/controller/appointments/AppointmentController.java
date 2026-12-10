package net.codejava.medical.controller.appointments;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import net.codejava.medical.common.ApiResponse;
import net.codejava.medical.common.BaseController;
import net.codejava.medical.dto.appointment.*;
import net.codejava.medical.service.appointment.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController extends BaseController {

    private final AppointmentStatusService appointmentStatusService;
    private final CreateAppointmentService createAppointmentService;
    private final CancelAppointmentService cancelAppointmentService;
    private final PatientAppointmentService patientAppointmentService;
    private final CompleteAppointmentService completeAppointmentService;

    @GetMapping
    @PreAuthorize(
            "hasRole('ADMIN') and hasAuthority('appointment:read')"
    )
    public ResponseEntity<ApiResponse<AppointmentStatusPageResponse>>
    getAppointmentsByStatus(
            @RequestParam(name = "status")
            @Pattern(
                    regexp = "PENDING|CONFIRMED|COMPLETED|CANCELLED|NO_SHOW",
                    message = "status phải là PENDING, CONFIRMED, COMPLETED, CANCELLED hoặc NO_SHOW"
            )
            String status,

            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "page phải lớn hơn hoặc bằng 0")
            int page,

            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "size phải lớn hơn hoặc bằng 1")
            @Max(value = 100, message = "size không được lớn hơn 100")
            int size
    ) {
        AppointmentStatusPageResponse result =
                appointmentStatusService.getAppointmentsByStatus(
                        status,
                        page,
                        size
                );

        return ResponseEntity.ok(createSuccessResponse(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('appointment:read')")
    public ResponseEntity<ApiResponse<AppointmentDetailResponse>>
    getAppointmentDetail(
            @PathVariable("id")
            @Positive(message = "id lịch hẹn phải là số nguyên dương")
            Long id,

            Authentication authentication
    ) {
        AppointmentDetailResponse result =
                patientAppointmentService.getAppointmentDetail(
                        id,
                        authentication
                );

        return ResponseEntity.ok(createSuccessResponse(result));
    }


    @PostMapping
    @PreAuthorize(
            "hasRole('PATIENT') and hasAuthority('appointment:create')"
    )
    public ResponseEntity<ApiResponse<CreateAppointmentResponse>>
    createAppointment(
            @Valid @RequestBody CreateAppointmentRequest request,
            Authentication authentication
    ) {
        CreateAppointmentResponse result =
                createAppointmentService.createAppointment(
                        request,
                        authentication.getName()
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createSuccessResponse(result));
    }


    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('appointment:cancel')")
    public ResponseEntity<ApiResponse<CancelAppointmentResponse>>
    cancelAppointment(
            @PathVariable("id")
            @Positive(message = "id lịch hẹn phải là số nguyên dương")
            Long id,

            Authentication authentication
    ) {
        CancelAppointmentResponse result =
                cancelAppointmentService.cancelAppointment(
                        id,
                        authentication
                );

        return ResponseEntity.ok(createSuccessResponse(result));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize(
            "hasRole('DOCTOR') and hasAuthority('appointment:complete')"
    )
    public ResponseEntity<ApiResponse<CompleteAppointmentResponse>>
    completeAppointment(
            @PathVariable("id")
            @Positive(message = "id lịch hẹn phải là số nguyên dương")
            Long id,

            @Valid @RequestBody CompleteAppointmentRequest request,

            Authentication authentication
    ) {
        CompleteAppointmentResponse result =
                completeAppointmentService.completeAppointment(
                        id,
                        request,
                        authentication.getName()
                );

        return ResponseEntity.ok(createSuccessResponse(result));
    }




}
