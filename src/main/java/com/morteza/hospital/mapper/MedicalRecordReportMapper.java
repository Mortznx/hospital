package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.MedicalRecordReportResponseDTO;
import com.morteza.hospital.entity.MedicalRecordReport;
import org.springframework.stereotype.Component;

@Component
public class MedicalRecordReportMapper {

    public MedicalRecordReportResponseDTO toResponse(MedicalRecordReport report) {
        return new MedicalRecordReportResponseDTO(
                report.getId(),
                report.getAuthor().getUsername(),
                report.getCreatedAt(),
                report.getSymptoms(),
                report.getNotes());
    }
}