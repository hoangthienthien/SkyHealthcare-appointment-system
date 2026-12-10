package net.codejava.medical.controller.patient;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import net.codejava.medical.common.ApiResponse;
import net.codejava.medical.common.BaseController;
import net.codejava.medical.dto.appointment.AppointmentPageResponse;
import net.codejava.medical.dto.medicalRecord.MedicalRecordPageResponse;
import net.codejava.medical.service.appointment.PatientAppointmentService;
import net.codejava.medical.service.medicalRecord.PatientMedicalRecordService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController extends BaseController {
    private final PatientAppointmentService patientAppointmentService;
    private final PatientMedicalRecordService patientMedicalRecordService;

    @GetMapping("/{id}/appointments")
    @PreAuthorize("hasAuthority('appointment:read')")
    public ResponseEntity<ApiResponse<AppointmentPageResponse>>
    getPatientAppointments(
        @PathVariable("id")
        @Positive(message = "id bệnh nhân phải là số nguyên dương")
        Long id,

        @RequestParam(name = "page", defaultValue = "0")
        @Min(value = 0, message = "page phải lớn hơn hoặc bằng 0")
        int page,

        @RequestParam(name = "size", defaultValue = "20")
        @Min(value = 1, message = "size phải lớn hơn hoặc bằng 1")
        @Max(value = 100, message = "size không được lớn hơn 100")
        int size,
        Authentication authentication
        )
    {
        AppointmentPageResponse result =
                patientAppointmentService.getPatientAppointments(
                        id,
                        page,
                        size,
                        authentication
                );

        return ResponseEntity.ok(createSuccessResponse(result));
    }

    @GetMapping("/{id}/medical-records")
    @PreAuthorize("hasAuthority('medical_record:read')")
    public ResponseEntity<ApiResponse<MedicalRecordPageResponse>>
    getPatientMedicalRecords(
            @PathVariable("id")
            @Positive(message = "id bệnh nhân phải là số nguyên dương")
            Long id,

            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "page phải lớn hơn hoặc bằng 0")
            int page,

            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "size phải lớn hơn hoặc bằng 1")
            @Max(value = 100, message = "size không được lớn hơn 100")
            int size,

            Authentication authentication
    ){
        MedicalRecordPageResponse result =
                patientMedicalRecordService.getPatientMedicalRecords(
                        id,
                        page,
                        size,
                        authentication
                );

        return ResponseEntity.ok(createSuccessResponse(result));
    }
}
