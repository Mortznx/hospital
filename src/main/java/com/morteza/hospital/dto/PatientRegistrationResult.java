package com.morteza.hospital.dto;

import com.morteza.hospital.entity.Patient;

/**
 * نتیجه‌ی ثبت بیمار:
 * <ul>
 *   <li>{@code reactivated == false} → پرونده‌ی تازه ساخته شد.</li>
 *   <li>{@code reactivated == true} → این کد ملی قبلاً ثبت شده بود و پرونده‌اش غیرفعال بود
 *       (مثلاً بعد از ترخیص)؛ همان پرونده دوباره فعال شد و هیچ رکورد تکراری‌ای ساخته نشد.</li>
 * </ul>
 */
public record PatientRegistrationResult(Patient patient, boolean reactivated) {
}
