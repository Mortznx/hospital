package com.morteza.hospital.dto;

public record PrescriptionItemResponseDTO(
        Long id,
        Long medicineId,
        String medicineName,
        String medicineUnit,
        String dosage,
        String frequency,
        String duration,
        Integer quantity,
        String instructions) {
}