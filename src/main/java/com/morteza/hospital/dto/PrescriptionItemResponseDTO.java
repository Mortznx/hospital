package com.morteza.hospital.dto;

import java.math.BigDecimal;

//

public record PrescriptionItemResponseDTO(
        Long id,
        Long medicineId,
        String medicineName,
        String medicineType,
        String medicineUnit,
        Integer quantity,
        String instructions,
        BigDecimal unitPrice,
        BigDecimal totalPrice) {
}