package com.morteza.hospital.dto;

public record MedRowDTO(Long medicineId, String medicineName,
                        String quantity, String notes) {
}
