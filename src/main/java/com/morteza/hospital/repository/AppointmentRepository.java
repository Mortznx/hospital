package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Appointment;
import com.morteza.hospital.enums.AppointmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Override
    @EntityGraph(attributePaths = {"patient", "doctor"})
    Page<Appointment> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    List<Appointment> findByPatientId(Long patientId);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    List<Appointment> findByDoctorId(Long doctorId);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    Page<Appointment> findByStatusIn(Collection<AppointmentStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    Page<Appointment> findByDoctorIdAndStatusIn(Long doctorId, Collection<AppointmentStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    Page<Appointment> findByDoctor_Department_IdAndStatusIn(Long departmentId, Collection<AppointmentStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    Page<Appointment> findByPatientIdAndDoctor_Department_IdAndStatusIn(Long patientId, Long departmentId, Collection<AppointmentStatus> statuses, Pageable pageable);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    Page<Appointment> findByPatientIdAndStatusIn(Long patientId, Collection<AppointmentStatus> statuses, Pageable pageable);

    List<Appointment> findByAppointmentDateTimeBetween(LocalDateTime start, LocalDateTime end);

    // کنترل تداخل: نوبت‌های فعال پزشک یا بیمار در یک بازه
    List<Appointment> findByDoctorIdAndStatusInAndAppointmentDateTimeBetween(
            Long doctorId, Collection<AppointmentStatus> statuses,
            LocalDateTime start, LocalDateTime end);

    List<Appointment> findByPatientIdAndStatusInAndAppointmentDateTimeBetween(
            Long patientId, Collection<AppointmentStatus> statuses,
            LocalDateTime start, LocalDateTime end);

    @Query("""
            select a.status as status, count(a) as total
            from Appointment a
            where a.appointmentDateTime >= :start and a.appointmentDateTime < :end
            group by a.status
            """)
    List<StatusCount> summarizeByStatus(@Param("start") LocalDateTime start,
                                        @Param("end") LocalDateTime end);

    @Query("""
            select a.status as status, count(a) as total
            from Appointment a
            where a.appointmentDateTime >= :start and a.appointmentDateTime < :end
              and a.doctor.department.id = :departmentId
            group by a.status
            """)
    List<StatusCount> summarizeByStatusAndDepartment(@Param("start") LocalDateTime start,
                                                     @Param("end") LocalDateTime end,
                                                     @Param("departmentId") Long departmentId);

    /** آیا بیمار نوبتِ لغونشده‌ی امروز/آینده دارد؟ (برای تصمیم «بیمار در جریان است») */
    @Query("""
            select count(a) > 0 from Appointment a
            where a.patient.id = :patientId
              and a.status <> com.morteza.hospital.enums.AppointmentStatus.CANCELLED
              and a.appointmentDateTime >= :now
            """)
    boolean existsUpcomingForPatient(@Param("patientId") Long patientId,
                                     @Param("now") LocalDateTime now);

    interface StatusCount {
        AppointmentStatus getStatus();

        long getTotal();
    }
}