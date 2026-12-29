package com.morteza.hospital.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

//
public record PrescriptionResponseDTO(
        Long id,
        Long medicalRecordId,
        String patientName,
        String patientCode,
        String doctorName,
        LocalDateTime prescriptionDate,
        String notes,
        boolean finalized,
        boolean printed,
        LocalDateTime printedAt,
        String printedBy,
        List<PrescriptionItemResponseDTO> items,
        BigDecimal totalAmount) {
}