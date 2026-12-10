package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Doctor;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    @Override
    @EntityGraph(attributePaths = "department")
    Page<Doctor> findAll(Pageable pageable);

    @EntityGraph(attributePaths = "department")
    List<Doctor> findByDepartmentId(Long departmentId);

    @EntityGraph(attributePaths = "department")
    Page<Doctor> findByDepartmentId(Long departmentId, Pageable pageable);

    long countByActiveTrueAndDepartmentId(Long departmentId);

    @EntityGraph(attributePaths = "department")
    List<Doctor> findByActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Doctor> findWithLockById(Long id);

    Optional<Doctor> findByMedicalCode(String medicalCode);

    boolean existsByMedicalCode(String medicalCode);

    boolean existsByNationalId(String nationalId);

    long countByActiveTrue();

    @Query("""
        select d from Doctor d
        where d.active = true
          and not exists (select 1 from User u where u.doctorProfile = d)
        """)
    List<Doctor> findActiveWithoutAccount();
}