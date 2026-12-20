package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {

    List<Equipment> findByActiveTrueOrderByNameAsc();

    /** جست‌وجوی تجهیزات فعال برای ویجت AJAX فرم درخواست (حداکثر ۲۰ نتیجه). */
    List<Equipment> findTop20ByActiveTrueAndNameContainingIgnoreCaseOrderByNameAsc(String query);

    boolean existsByName(String name);
}
