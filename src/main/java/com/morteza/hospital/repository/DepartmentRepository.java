package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DepartmentRepository extends JpaRepository<Department, Long> {

    Optional<Department> findByName(String name);

    List<Department> findByActiveTrue();

    boolean existsByName(String name);
}