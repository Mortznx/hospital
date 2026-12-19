package com.morteza.hospital.dto;

/**
 * گزینه‌ی انتخابیِ پرستار در فرم بستری.
 * <p>
 * فقط داده‌ی لازم برای نمایش و فیلتر سمت مرورگر (بر اساس بخش) را دارد تا در قالب،
 * بدون نیاز به بارگذاری موجودیت‌های وابسته، استفاده شود.
 */
public record NurseOptionDTO(Long id,
                             String fullName,
                             String licenseNumber,
                             Long departmentId,
                             String departmentName) {
}
