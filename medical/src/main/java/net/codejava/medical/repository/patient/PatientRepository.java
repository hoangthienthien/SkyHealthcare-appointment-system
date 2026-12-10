 package net.codejava.medical.repository.patient;

import net.codejava.medical.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient,Long> {
    @Query("""
            select u.username
            from Patient p
            join p.user u
            where p.id = :patientId
            """)
    Optional<String> findOwnerUsernameById(
            @Param("patientId") Long patientId
    );

    /*
    JWT filter hiện đặt username làm principal. Service dùng username đó để tìm Patient thực tế trong database
    Không lấy patient ID từ body => Vì có thể dùng danh tính người khác để đặt thêm lịch
    */
    @Query("""
            select p
            from Patient p
            join p.user u
            where u.username = :username
            """)
    Optional<Patient> findByUsername(
            @Param("username") String username
    );
}
