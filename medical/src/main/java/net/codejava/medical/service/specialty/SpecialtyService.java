package net.codejava.medical.service.specialty;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.specialty.SpecialtyItemResponse;
import net.codejava.medical.repository.specialty.SpecialtyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SpecialtyService {
    private final SpecialtyRepository specialtyRepository;
    @Transactional(readOnly = true)
    public List<SpecialtyItemResponse> getSpecialties() {
        return specialtyRepository.findAllSummaries();
    }
}
