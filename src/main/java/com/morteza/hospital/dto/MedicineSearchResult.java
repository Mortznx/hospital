package com.morteza.hospital.dto;

/** نتیجه‌ی جست‌وجوی AJAX دارو برای فرم پرونده‌ی پزشکی. */
public record MedicineSearchResult(Long id, String name, String medicineType,
                                   String unit, Integer stockQuantity,
                                   java.math.BigDecimal price) {
}