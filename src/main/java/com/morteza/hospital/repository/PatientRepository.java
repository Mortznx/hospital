package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Patient;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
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

    @Query("select max(p.patientCode) from Patient p where p.patientCode like 'P-______'")
    Optional<String> findMaxGeneratedPatientCode();
}