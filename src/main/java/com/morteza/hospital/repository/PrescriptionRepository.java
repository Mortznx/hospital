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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Prescription p where p.id = :id")
    Optional<Prescription> findByIdForPrint(@Param("id") Long id);

    @EntityGraph(attributePaths = {"medicalRecord", "medicalRecord.patient",
            "medicalRecord.doctor", "items", "items.medicine"})
    List<Prescription> findAllByOrderByPrescriptionDateDesc();
}
