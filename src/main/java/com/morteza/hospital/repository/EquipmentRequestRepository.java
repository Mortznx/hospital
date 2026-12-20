package com.morteza.hospital.repository;

import com.morteza.hospital.entity.EquipmentRequest;
import com.morteza.hospital.enums.EquipmentRequestStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRequestRepository extends JpaRepository<EquipmentRequest, Long> {

    /** درخواست‌های یک پرستار، جدیدترین اول (صفحه‌ی «درخواست‌های تجهیزات من»). */
    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    List<EquipmentRequest> findByNurseIdOrderByRequestDateDesc(Long nurseId);

    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    List<EquipmentRequest> findByPatientIdOrderByRequestDateDesc(Long patientId);

    /** فهرست‌های انبار: قدیمی‌ترین اول (نوبت رسیدگی). */
    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    List<EquipmentRequest> findByStatusOrderByRequestDateAsc(EquipmentRequestStatus status);

    /** درخواست‌های یک بخش (صفحه‌ی «درخواست‌های بخش»)، جدیدترین اول. */
    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    List<EquipmentRequest> findByDepartmentIdOrderByRequestDateDesc(Long departmentId);

    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    List<EquipmentRequest> findByDepartmentIdAndStatusOrderByRequestDateDesc(Long departmentId,
                                                                             EquipmentRequestStatus status);

    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    List<EquipmentRequest> findAllByOrderByRequestDateDesc();

    long countByStatus(EquipmentRequestStatus status);

    @Override
    @EntityGraph(attributePaths = {"patient", "nurse", "department", "items", "items.equipment"})
    Optional<EquipmentRequest> findById(Long id);
}
