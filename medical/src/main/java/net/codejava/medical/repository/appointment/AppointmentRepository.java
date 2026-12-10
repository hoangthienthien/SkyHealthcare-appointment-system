package net.codejava.medical.repository.appointment;

import net.codejava.medical.dto.appointment.AppointmentDetailResponse;
import net.codejava.medical.dto.appointment.AppointmentItemResponse;
import net.codejava.medical.dto.appointment.AppointmentStatusItemResponse;
import net.codejava.medical.entity.Appointment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    //Tìm lịch sử lịch hẹn thông qua Id của bệnh nhân
    @Query(
            value = """
                    select new net.codejava.medical.dto.appointment.AppointmentItemResponse(
                        a.id,
                        a.appointmentCode,
                        a.status,
                        a.reason,
                        a.consultationFee,
                        a.createdAt,
                        a.cancelledAt,
                        ts.id,
                        ts.slotDate,
                        ts.session,
                        ts.startsAt,
                        ts.endsAt,
                        d.id,
                        d.doctorCode,
                        u.fullName,
                        s.name
                    )
                    from Appointment a
                    join a.timeSlot ts
                    join ts.doctor d
                    join d.user u
                    join d.specialty s
                    where a.patient.id = :patientId
                    order by a.createdAt desc, a.id desc
                    """,
            countQuery = """
                    select count(a)
                    from Appointment a
                    where a.patient.id = :patientId
                    """
    )
    Page<AppointmentItemResponse> findHistoryByPatientId(
            @Param("patientId") Long patientId,
            Pageable pageable
    );


    //Xem all danh sách lịch hẹn có trong hệ thống
    @Query(
            value = """
                    select new net.codejava.medical.dto.appointment.AppointmentStatusItemResponse(
                        a.id,
                        a.appointmentCode,
                        p.id,
                        p.patientCode,
                        ts.id,
                        ts.slotDate,
                        ts.session,
                        ts.startsAt,
                        d.id,
                        d.doctorCode,
                        a.status,
                        a.createdAt
                    )
                    from Appointment a
                    join a.patient p
                    join a.timeSlot ts
                    join ts.doctor d
                    where a.status = :status
                    order by a.createdAt desc, a.id desc
                    """,
            countQuery = """
                    select count(a)
                    from Appointment a
                    where a.status = :status
                    """
    )
    Page<AppointmentStatusItemResponse> findByStatusForAdmin(
            @Param("status") String status,
            Pageable pageable
    );


    /*
    - Kiểm tra xem cuôc hẹn này có đang hoạt động hay không
    - Có nghĩa là appointment chưa hủy, gồm PENDING, CONFIRMED, COMPLETED, NO_SHOW
    => Quy tắc 1 bệnh nhân không có 2 appointment chưa hủy trong cùng 1 slot
    */
    @Query("""
            select case 
                when count(a) > 0 then true 
                else false end
            from Appointment a
            where a.patient.id = :patientId
              and a.timeSlot.id = :timeSlotId
              and a.status <> 'CANCELLED'
            """)
    boolean existsActiveAppointment(
            @Param("patientId") Long patientId,
            @Param("timeSlotId") Long timeSlotId
    );

    @Query("""
            select u.username
            from Appointment a
            join a.patient p
            join p.user u
            where a.id = :appointmentId
            """)
    Optional<String> findOwnerUsernameByAppointmentId(
            @Param("appointmentId") Long appointmentId
    );

    @Query("""
            select new net.codejava.medical.dto.appointment.AppointmentDetailResponse(
                a.id,
                a.appointmentCode,
                a.status,
                a.reason,
                a.consultationFee,
                a.createdAt,
                a.updatedAt,
                a.cancelledAt,
                p.id,
                p.patientCode,
                pu.fullName,
                ts.id,
                ts.code,
                ts.slotDate,
                ts.session,
                ts.startsAt,
                ts.endsAt,
                d.id,
                d.doctorCode,
                du.fullName,
                s.name
            )
            from Appointment a
            join a.patient p
            join p.user pu
            join a.timeSlot ts
            join ts.doctor d
            join d.user du
            join d.specialty s
            where a.id = :appointmentId
            """)
    Optional<AppointmentDetailResponse> findDetailById(
            @Param("appointmentId") Long appointmentId
    );

    @Query("""
            select u.username
            from Appointment a
            join a.timeSlot ts
            join ts.doctor d
            join d.user u
            where a.id = :appointmentId
            """)
    Optional<String> findAssignedDoctorUsernameByAppointmentId(
            @Param("appointmentId") Long appointmentId
    );
}
