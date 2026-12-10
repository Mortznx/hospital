package com.morteza.hospital.repository;

import com.morteza.hospital.entity.WardReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WardReportRepository extends JpaRepository<WardReport, Long> {

    List<WardReport> findByPatientIdOrderByReportDateDesc(Long patientId);
}
