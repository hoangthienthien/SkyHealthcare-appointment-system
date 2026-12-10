package net.codejava.medical.controller.doctor;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import net.codejava.medical.common.ApiResponse;
import net.codejava.medical.common.BaseController;
import net.codejava.medical.dto.doctor.DoctorDetailResponse;
import net.codejava.medical.dto.doctor.DoctorPageResponse;
import net.codejava.medical.dto.slot.TimeSlotPageResponse;
import net.codejava.medical.service.doctor.DoctorService;
import net.codejava.medical.service.slot.TimeSlotService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController extends BaseController {
    private final DoctorService doctorService;
    private final TimeSlotService timeSlotService;

    @GetMapping
    @PreAuthorize("hasAuthority('doctor:read')")
    public ResponseEntity<ApiResponse<DoctorPageResponse>> getDoctors(
            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "page phải lớn hơn hoặc bằng 0")
            int page,

            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "size phải lớn hơn hoặc bằng 1")
            @Max(value = 100, message = "size không được lớn hơn 100")
            int size
    )
    {
        DoctorPageResponse result = doctorService.getDoctors(page, size);
        return ResponseEntity.ok(createSuccessResponse(result));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('doctor:read')")
    public ResponseEntity<ApiResponse<DoctorDetailResponse>> getDoctorDetail(
            @PathVariable("id")
            @Positive(message = "id bác sĩ phải là số nguyên dương")
            Long id
    ) {
        DoctorDetailResponse result = doctorService.getDoctorDetail(id);
        return ResponseEntity.ok(createSuccessResponse(result));
    }

    @GetMapping("/{id}/slots")
    @PreAuthorize("hasAuthority('slot:read')")
    public ResponseEntity<ApiResponse<TimeSlotPageResponse>> getDoctorSlots(
            @PathVariable("id")
            @Positive(message = "id bác sĩ phải là số nguyên dương")
            Long id,

            @RequestParam(name = "date")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate date,

            @RequestParam(name = "status", required = false)
            @Pattern(
                    regexp = "OPEN|CLOSED|CANCELLED",
                    message = "status phải là OPEN, CLOSED hoặc CANCELLED"
            )
            String status,

            @RequestParam(name = "sort", defaultValue = "asc")
            @Pattern(
                    regexp = "asc|desc",
                    message = "sort phải là asc hoặc desc"
            )
            String sort,

            @RequestParam(name = "page", defaultValue = "0")
            @Min(value = 0, message = "page phải lớn hơn hoặc bằng 0")
            int page,

            @RequestParam(name = "size", defaultValue = "20")
            @Min(value = 1, message = "size phải lớn hơn hoặc bằng 1")
            @Max(value = 100, message = "size không được lớn hơn 100")
            int size
    ) {
        TimeSlotPageResponse result = timeSlotService.getDoctorSlots(
                id,
                date,
                status,
                sort,
                page,
                size
        );
        return ResponseEntity.ok(createSuccessResponse(result));
    }
}
