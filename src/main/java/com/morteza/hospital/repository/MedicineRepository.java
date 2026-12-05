package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {

    List<Medicine> findByActiveTrue();

    List<Medicine> findByNameContainingIgnoreCase(String name);

    boolean existsByName(String name);
}