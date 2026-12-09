package com.morteza.hospital.dto;

import com.morteza.hospital.enums.BedStatus;

/**
 * یک ردیف جدول تخت‌ها در صفحه‌ی جزئیات اتاق:
 * وضعیت تخت + در صورت اشغال بودن، اطلاعات مختصر بیمارِ بستری.
 */
public record RoomBedDTO(
        Long id,
        String bedNumber,
        BedStatus status,
        // پر می‌شود فقط اگر بستری فعالی روی این تخت وجود داشته باشد
        Long admissionId,
        Long patientId,
        String patientName,
        String patientCode) {
}