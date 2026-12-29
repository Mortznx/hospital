package com.morteza.hospital.dto;

import java.time.LocalDateTime;

public record PrescriptionListItem(
        Long id,
        Long medicalRecordId,
        String patientName,
        String patientCode,
        String doctorName,
        LocalDateTime prescriptionDate,
        int itemCount,
        boolean printed) {
}
