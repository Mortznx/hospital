package com.morteza.hospital.dto;

import java.time.LocalDateTime;

/** یک ردیف در فهرست «نسخه‌های تجویزی»؛ هر ردیف = یک پرونده‌ی حاوی دارو. */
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
