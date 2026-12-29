package com.morteza.hospital.dto;


import java.time.LocalDateTime;
//
public record WardReportResponseDTO(
        Long id,
        Long patientId,
        String patientName,
        String authorUsername,
        LocalDateTime reportDate,
        String symptoms,
        String notes) {
}
