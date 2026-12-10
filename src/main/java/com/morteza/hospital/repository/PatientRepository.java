package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.enums.AdmissionStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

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

    @Query(value = """
            select distinct p from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = :admitted
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId))
            """,
           countQuery = """
            select count(distinct p) from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = :admitted
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId))
            """)
    Page<Patient> findWardPatients(@Param("departmentId") Long departmentId,
                                   @Param("admitted") AdmissionStatus admitted,
                                   Pageable pageable);

    @Query(value = """
            select distinct p from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = :admitted
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId))
              and (lower(p.lastName) like lower(concat('%', :q, '%'))
                or lower(p.firstName) like lower(concat('%', :q, '%')))
            """,
           countQuery = """
            select count(distinct p) from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = :admitted
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId))
              and (lower(p.lastName) like lower(concat('%', :q, '%'))
                or lower(p.firstName) like lower(concat('%', :q, '%')))
            """)
    Page<Patient> searchWardPatients(@Param("departmentId") Long departmentId,
                                     @Param("admitted") AdmissionStatus admitted,
                                     @Param("q") String q,
                                     Pageable pageable);

    @Query("""
            select count(distinct p) from Patient p
            where (exists (select 1 from Admission a
                           where a.patient = p and a.status = :admitted
                             and a.bed.room.department.id = :departmentId)
                or exists (select 1 from Appointment ap
                           where ap.patient = p and ap.doctor.department.id = :departmentId))
            """)
    long countWardPatients(@Param("departmentId") Long departmentId,
                           @Param("admitted") AdmissionStatus admitted);
}