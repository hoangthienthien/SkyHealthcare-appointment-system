package net.codejava.medical.controller.specialty;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.common.ApiResponse;
import net.codejava.medical.common.BaseController;
import net.codejava.medical.dto.specialty.SpecialtyItemResponse;
import net.codejava.medical.service.specialty.SpecialtyService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/specialties")
@RequiredArgsConstructor
public class SpecialtyController extends BaseController {
    private final SpecialtyService specialtyService;
    @GetMapping
    @PreAuthorize("hasAuthority('doctor:read')")
    public ResponseEntity<ApiResponse<List<SpecialtyItemResponse>>> getSpecialties() {
        List<SpecialtyItemResponse> result = specialtyService.getSpecialties();
        return ResponseEntity.ok(createSuccessResponse(result));
    }
}
