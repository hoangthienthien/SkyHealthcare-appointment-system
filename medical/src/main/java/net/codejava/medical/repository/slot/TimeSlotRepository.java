package net.codejava.medical.repository.slot;

import net.codejava.medical.entity.TimeSlot;
import net.codejava.medical.dto.slot.TimeSlotItemResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import java.util.Optional;

import java.time.LocalDate;

@Repository
public interface TimeSlotRepository extends JpaRepository<TimeSlot,Long> {
    @Query(
            value = """
                    select new net.codejava.medical.dto.slot.TimeSlotItemResponse(
                        ts.id,
                        ts.code,
                        d.doctorCode,
                        ts.slotDate,
                        ts.session,
                        ts.startsAt,
                        ts.endsAt,
                        ts.maxCapacity,
                        ts.bookedCount,
                        ts.status
                    )
                    from TimeSlot ts
                    join ts.doctor d
                    where d.id = :doctorId
                      and d.active = true
                      and ts.slotDate = :date
                    """,
            countQuery = """
                    select count(ts)
                    from TimeSlot ts
                    join ts.doctor d
                    where d.id = :doctorId
                      and d.active = true
                      and ts.slotDate = :date
                    """
    )
    Page<TimeSlotItemResponse> findByDoctorAndDate(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            Pageable pageable
    );


    //
    @Query(
            value = """
                    select new net.codejava.medical.dto.slot.TimeSlotItemResponse(
                        ts.id,
                        ts.code,
                        d.doctorCode,
                        ts.slotDate,
                        ts.session,
                        ts.startsAt,
                        ts.endsAt,
                        ts.maxCapacity,
                        ts.bookedCount,
                        ts.status
                    )
                    from TimeSlot ts
                    join ts.doctor d
                    where d.id = :doctorId
                      and d.active = true
                      and ts.slotDate = :date
                      and ts.status = :status
                    """,
            countQuery = """
                    select count(ts)
                    from TimeSlot ts
                    join ts.doctor d
                    where d.id = :doctorId
                      and d.active = true
                      and ts.slotDate = :date
                      and ts.status = :status
                    """
    )
    Page<TimeSlotItemResponse> findByDoctorAndDateAndStatus(
            @Param("doctorId") Long doctorId,
            @Param("date") LocalDate date,
            @Param("status") String status,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select ts from TimeSlot ts where ts.id = :id")
    Optional<TimeSlot> findByIdForUpdate(@Param("id") Long id); 

    // Vì sao KHÔNG DÙNG JOIN FETCH ts.doctor trong câu FOR UPDATE bởi vì nếu
    // làm vậy thì PostgreSQL sẽ khóa luôn cả dòng bảng doctors !
    //=> Nếu 2 bệnh nhân đặt 2 ca khám KHÁC NHAU của cùng 1 bác sĩ thì họ vô tình phải đứng chờ nhau vì bị khóa chung dòng doctors
    
}

