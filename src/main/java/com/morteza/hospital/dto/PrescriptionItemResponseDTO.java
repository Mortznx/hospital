package com.morteza.hospital.dto;

public record PrescriptionItemResponseDTO(
        Long id,
        Long medicineId,
        String medicineName,
        String medicineType,
        String medicineUnit,
        Integer quantity,
        String instructions) {
}
