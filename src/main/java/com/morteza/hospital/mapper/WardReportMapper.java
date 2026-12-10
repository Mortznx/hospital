package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.WardReportResponseDTO;
import com.morteza.hospital.entity.WardReport;
import org.springframework.stereotype.Component;

@Component
public class WardReportMapper {

    public WardReportResponseDTO toResponse(WardReport report) {
        return new WardReportResponseDTO(
                report.getId(),
                report.getPatient().getId(),
                report.getPatient().getFullName(),
                report.getAuthor().getUsername(),
                report.getReportDate(),
                report.getSymptoms(),
                report.getNotes());
    }
}
