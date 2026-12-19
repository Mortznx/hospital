package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Patient;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)

    Optional<Patient> findByNationalId(String nationalId);

    Optional<Patient> findByPatientCode(String patientCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Patient> findWithLockById(Long id);

    List<Patient> findByLastNameContainingIgnoreCase(String lastName);

    long countByActiveTrue();

    boolean existsByNationalId(String nationalId);

    @Query("""
            select max(p.patientCode) from Patient p where p.patientCode like 'P-______'
            """)
    Optional<String> findMaxGeneratedPatientCode();

    // ---------- نمای «بخش» (برای حساب پذیرش متصل به بخش) ----------

    /**
     * بیمارانِ «در جریانِ» یک بخش:
     * <ul>
     *   <li>بستریِ فعال در تختی از همان بخش، یا</li>
     *   <li>نوبتِ <b>لغونشده‌ی امروز/آینده</b> با پزشکی از همان بخش، به شرطی که این نوبت
     *       <b>بعد از آخرین ترخیص</b> بیمار باشد.</li>
     * </ul>
     * شرط دوم باعث می‌شود بیمار بعد از ترخیص فوراً از فهرست بخش حذف شود (قبلاً نوبت‌های
     * گذشته‌اش او را در فهرست نگه می‌داشت)؛ ولی اگر برای آینده نوبت تازه گرفته باشد،
     * دوباره در فهرست همان بخش دیده می‌شود.
     */
    @Query(value = """
            select distinct p from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId
                             and ap.status <> com.morteza.hospital.enums.AppointmentStatus.CANCELLED
                             and ap.appointmentDateTime >= :now
                             and (not exists (select 1 from Admission d0
                                              where d0.patient = p
                                                and d0.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED)
                                  or ap.appointmentDateTime > (select max(d2.dischargeDate) from Admission d2
                                                               where d2.patient = p
                                                                 and d2.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED))))
            """,
           countQuery = """
            select count(distinct p) from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId
                             and ap.status <> com.morteza.hospital.enums.AppointmentStatus.CANCELLED
                             and ap.appointmentDateTime >= :now
                             and (not exists (select 1 from Admission d0
                                              where d0.patient = p
                                                and d0.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED)
                                  or ap.appointmentDateTime > (select max(d2.dischargeDate) from Admission d2
                                                               where d2.patient = p
                                                                 and d2.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED))))
            """)
    Page<Patient> findWardPatients(@Param("departmentId") Long departmentId,
                                   @Param("now") LocalDateTime now,
                                   Pageable pageable);

    @Query(value = """
            select distinct p from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId
                             and ap.status <> com.morteza.hospital.enums.AppointmentStatus.CANCELLED
                             and ap.appointmentDateTime >= :now
                             and (not exists (select 1 from Admission d0
                                              where d0.patient = p
                                                and d0.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED)
                                  or ap.appointmentDateTime > (select max(d2.dischargeDate) from Admission d2
                                                               where d2.patient = p
                                                                 and d2.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED))))
              and (lower(p.lastName) like lower(concat('%', :q, '%'))
                or lower(p.firstName) like lower(concat('%', :q, '%')))
            """,
           countQuery = """
            select count(distinct p) from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId
                             and ap.status <> com.morteza.hospital.enums.AppointmentStatus.CANCELLED
                             and ap.appointmentDateTime >= :now
                             and (not exists (select 1 from Admission d0
                                              where d0.patient = p
                                                and d0.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED)
                                  or ap.appointmentDateTime > (select max(d2.dischargeDate) from Admission d2
                                                               where d2.patient = p
                                                                 and d2.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED))))
              and (lower(p.lastName) like lower(concat('%', :q, '%'))
                or lower(p.firstName) like lower(concat('%', :q, '%')))
            """)
    Page<Patient> searchWardPatients(@Param("departmentId") Long departmentId,
                                     @Param("now") LocalDateTime now,
                                     @Param("q") String q,
                                     Pageable pageable);

    // ---------- نمای «پرستار» ----------

    /**
     * بیمارانِ یک پرستار: بیمارانی که <b>بستریِ فعال</b>شان به این پرستار سپرده شده است.
     * فقط همین مجموعه در صفحه‌ی بیماران به پرستار نشان داده می‌شود؛ سابقه‌ی بستری/پرونده‌ی
     * هر بیمار از صفحه‌ی جزئیاتِ خودش در دسترس است.
     *
     * @param q اگر خالی/null باشد فیلتری روی نام اعمال نمی‌شود
     */
    @Query(value = """
            select distinct p from Patient p
            where exists (select 1 from Admission a
                          where a.patient = p
                            and a.nurse.id = :nurseId
                            and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED)
              and (:q is null or :q = ''
                   or lower(p.lastName) like lower(concat('%', :q, '%'))
                   or lower(p.firstName) like lower(concat('%', :q, '%'))
                   or lower(p.patientCode) like lower(concat('%', :q, '%')))
            """,
           countQuery = """
            select count(distinct p) from Patient p
            where exists (select 1 from Admission a
                          where a.patient = p
                            and a.nurse.id = :nurseId
                            and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED)
              and (:q is null or :q = ''
                   or lower(p.lastName) like lower(concat('%', :q, '%'))
                   or lower(p.firstName) like lower(concat('%', :q, '%'))
                   or lower(p.patientCode) like lower(concat('%', :q, '%')))
            """)
    Page<Patient> findNursePatients(@Param("nurseId") Long nurseId,
                                    @Param("q") String q,
                                    Pageable pageable);

    @Query("""
            select count(distinct p) from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = com.morteza.hospital.enums.AdmissionStatus.ADMITTED
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId
                             and ap.status <> com.morteza.hospital.enums.AppointmentStatus.CANCELLED
                             and ap.appointmentDateTime >= :now
                             and (not exists (select 1 from Admission d0
                                              where d0.patient = p
                                                and d0.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED)
                                  or ap.appointmentDateTime > (select max(d2.dischargeDate) from Admission d2
                                                               where d2.patient = p
                                                                 and d2.status = com.morteza.hospital.enums.AdmissionStatus.DISCHARGED))))
            """)
    long countWardPatients(@Param("departmentId") Long departmentId,
                           @Param("now") LocalDateTime now);
}
