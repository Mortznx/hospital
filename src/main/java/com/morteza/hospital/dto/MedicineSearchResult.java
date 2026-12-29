package com.morteza.hospital.dto;

public record MedicineSearchResult(Long id, String name, String medicineType,
                                   String unit, Integer stockQuantity,
                                   java.math.BigDecimal price) {
}