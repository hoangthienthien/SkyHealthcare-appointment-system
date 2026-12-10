package net.codejava.medical.repository.medicalRecord;

import net.codejava.medical.dto.medicalRecord.MedicalRecordItemResponse;
import net.codejava.medical.entity.MedicalRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicalRecordRepository extends JpaRepository<MedicalRecord,Long> {
    @Query(
            value = """
                    select new net.codejava.medical.dto.medicalRecord.MedicalRecordItemResponse(
                        mr.id,
                        a.id,
                        a.appointmentCode,
                        ts.slotDate,
                        ts.session,
                        d.id,
                        d.doctorCode,
                        u.fullName,
                        s.name,
                        mr.diagnosis,
                        mr.clinicalNotes,
                        mr.treatmentPlan,
                        mr.recordedAt
                    )
                    from MedicalRecord mr
                    join mr.appointment a
                    join a.timeSlot ts
                    join ts.doctor d
                    join d.user u
                    join d.specialty s
                    where a.patient.id = :patientId
                    order by mr.recordedAt desc, mr.id desc
                    """,
            countQuery = """
                    select count(mr)
                    from MedicalRecord mr
                    join mr.appointment a
                    where a.patient.id = :patientId
                    """
    )
    Page<MedicalRecordItemResponse> findHistoryByPatientId(
            @Param("patientId") Long patientId,
            Pageable pageable
    );

    @Query("""
            select case
                when count(mr) > 0 then true
                else false
            end
            from MedicalRecord mr
            where mr.appointment.id = :appointmentId
            """)
    boolean existsByAppointmentId(
            @Param("appointmentId") Long appointmentId
    );



}
