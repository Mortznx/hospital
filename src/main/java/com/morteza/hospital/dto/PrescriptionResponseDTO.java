package com.morteza.hospital.dto;

import java.time.LocalDateTime;
import java.util.List;

public record PrescriptionResponseDTO(
        Long id,
        Long medicalRecordId,
        String patientName,
        LocalDateTime prescriptionDate,
        String notes,
        boolean finalized,
        List<PrescriptionItemResponseDTO> items) {
}