package com.morteza.hospital.dto;

/** یک ردیف داروی انتخاب‌شده در فرم پرونده — برای نمایش مجدد بعد از خطای فرم. */
public record MedRowDTO(Long medicineId, String medicineName,
                        String quantity, String notes) {
}
