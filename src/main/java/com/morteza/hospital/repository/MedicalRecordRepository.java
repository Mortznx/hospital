package com.morteza.hospital.repository;

import com.morteza.hospital.entity.MedicalRecord;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

/**
 * عمداً JpaRepository را extend نمی‌کند: پرونده پزشکی حذف‌ناپذیر است
 * و نباید delete/deleteAll در دسترس باشد.
 */
public interface MedicalRecordRepository extends Repository<MedicalRecord, Long> {

    MedicalRecord save(MedicalRecord record);

    Optional<MedicalRecord> findById(Long id);

    boolean existsByAppointmentId(Long appointmentId);

    // MedicalRecordRepository
    @EntityGraph(attributePaths = {"patient", "doctor"})
    List<MedicalRecord> findByPatientId(Long patientId);

    @EntityGraph(attributePaths = {"patient", "doctor"})
    List<MedicalRecord> findByDoctorId(Long doctorId);
}