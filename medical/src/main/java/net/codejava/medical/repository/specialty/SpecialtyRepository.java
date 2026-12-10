package net.codejava.medical.repository.specialty;


import net.codejava.medical.dto.specialty.SpecialtyItemResponse;
import net.codejava.medical.entity.Specialty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SpecialtyRepository extends JpaRepository<Specialty, Long> {
    @Query("""
            select new net.codejava.medical.dto.specialty.SpecialtyItemResponse(
                s.id,
                s.code,
                s.name,
                s.description
            )
            from Specialty s
            order by s.name asc, s.id asc
            """)
    List<SpecialtyItemResponse> findAllSummaries();
}
