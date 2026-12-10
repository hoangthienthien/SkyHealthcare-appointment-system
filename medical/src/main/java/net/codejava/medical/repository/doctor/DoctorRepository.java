package net.codejava.medical.repository.doctor;

import net.codejava.medical.dto.doctor.DoctorDetailResponse;
import net.codejava.medical.dto.doctor.DoctorListItemResponse;
import net.codejava.medical.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface DoctorRepository extends JpaRepository<Doctor,Long> {
    @Query(
            value = """
                    select new net.codejava.medical.dto.doctor.DoctorListItemResponse(
                        d.id,
                        d.doctorCode,
                        u.fullName,
                        s.id,
                        s.code,
                        s.name,
                        d.yearsOfExperience,
                        d.consultationFee
                    )
                    from Doctor d
                    join d.user u
                    join d.specialty s
                    where d.active = true
                    order by d.doctorCode asc
                    """,
            countQuery = """
                    select count(d)
                    from Doctor d
                    where d.active = true
                    """
    )
    Page<DoctorListItemResponse> findActiveDoctorSummaries(Pageable pageable);

    boolean existsByIdAndActiveTrue(Long id);

    @Query("""
            select new net.codejava.medical.dto.doctor.DoctorDetailResponse(
                d.id,
                d.doctorCode,
                u.fullName,
                s.id,
                s.code,
                s.name,
                d.licenseNumber,
                d.yearsOfExperience,
                d.consultationFee,
                d.biography
            )
            from Doctor d
            join d.user u
            join d.specialty s
            where d.id = :doctorId
              and d.active = true
            """)
    /*
    Vì sao Optinal: Bởi vì id là khóa chính nên query trả tối đa về một dòng, nhưng có thể không có dòng nào
    => Chúng ta sẽ dùng Optinal để biểu diễn việc đó
    */
    Optional<DoctorDetailResponse> findActiveDetailById(
            @Param("doctorId") Long doctorId
    );
}
