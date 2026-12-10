package com.morteza.hospital.repository;

import com.morteza.hospital.entity.Prescription;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    List<Prescription> findByMedicalRecordId(Long recordId);

    /** اولین عملیات در تراکنش چاپ: «ردیف نسخه» را قفل می‌کند تا دو چاپ هم‌زمان این نسخه سریال شوند. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Prescription p where p.id = :id")
    Optional<Prescription> findByIdForPrint(@Param("id") Long id);

    /** برای فهرست «نسخه‌های تجویزی»؛ همه‌ی داده‌ها در یک کوئری (بیمار، پزشک، اقلام و دارو). */
    @EntityGraph(attributePaths = {"medicalRecord", "medicalRecord.patient",
            "medicalRecord.doctor", "items", "items.medicine"})
    List<Prescription> findAllByOrderByPrescriptionDateDesc();
}
