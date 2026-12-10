package com.morteza.hospital.dto;

import java.time.LocalDateTime;

public record MedicalRecordReportResponseDTO(
        Long id,
        String authorUsername,
        LocalDateTime createdAt,
        String symptoms,
        String notes) {
}