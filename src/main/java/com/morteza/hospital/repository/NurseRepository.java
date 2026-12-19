package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Nurse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NurseRepository extends JpaRepository<Nurse, Long> {

    List<Nurse> findByActiveTrueOrderByLastNameAscFirstNameAsc();

    List<Nurse> findByDepartmentIdAndActiveTrueOrderByLastNameAscFirstNameAsc(Long departmentId);

    List<Nurse> findAllByOrderByLastNameAscFirstNameAsc();

    Optional<Nurse> findByUserId(Long userId);

    Optional<Nurse> findByUserUsername(String username);

    boolean existsByNationalId(String nationalId);

    boolean existsByLicenseNumber(String licenseNumber);
}
