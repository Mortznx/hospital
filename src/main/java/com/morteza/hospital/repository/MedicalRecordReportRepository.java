package com.morteza.hospital.repository;

import com.morteza.hospital.entity.MedicalRecordReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicalRecordReportRepository extends JpaRepository<MedicalRecordReport, Long> {

    List<MedicalRecordReport> findByMedicalRecordIdOrderByCreatedAtDesc(Long recordId);
}