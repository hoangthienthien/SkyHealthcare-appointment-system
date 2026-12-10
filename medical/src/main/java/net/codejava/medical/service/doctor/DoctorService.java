package net.codejava.medical.service.doctor;

import lombok.RequiredArgsConstructor;
import net.codejava.medical.dto.doctor.DoctorDetailResponse;
import net.codejava.medical.dto.doctor.DoctorListItemResponse;
import net.codejava.medical.dto.doctor.DoctorPageResponse;
import net.codejava.medical.exception.AppException;
import net.codejava.medical.exception.ErrorCode;
import net.codejava.medical.repository.doctor.DoctorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DoctorService {
    private final DoctorRepository doctorRepository;

    @Transactional(readOnly = true)
    public DoctorPageResponse getDoctors(int page, int size){
        Page<DoctorListItemResponse> result = doctorRepository.findActiveDoctorSummaries(PageRequest.of(page, size));
        return new DoctorPageResponse(
                result.getContent(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext()
        );
    }

    @Transactional(readOnly = true)
    public DoctorDetailResponse getDoctorDetail(Long id){
        return doctorRepository.findActiveDetailById(id)
                .orElseThrow(()-> new AppException(ErrorCode.DOCTOR_NOT_FOUND)
                );
    }
}
