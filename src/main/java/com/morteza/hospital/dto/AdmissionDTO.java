package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * فرم بستری.
 *
 * @param patientId       بیمار
 * @param bedId           تخت آزاد
 * @param nurseId         پرستار مسئول؛ باید از پرستارانِ فعالِ <b>بخشِ همان تخت</b> باشد
 *                        (اعتبارسنجی سمت سرور در {@code AdmissionService})
 * @param admissionReason علت بستری
 */
public record AdmissionDTO(
        @NotNull Long patientId,
        @NotNull Long bedId,
        @NotBlank @Size(max = 500) String admissionReason,
        /* اختیاری: پرستار مسئول؛ هنگام بستری از فهرست پرستاران همان بخش انتخاب می‌شود */
        Long nurseId) {

    /** سازنده‌ی سه‌آرگومانی (بستری بدون پرستار) — برای سازگاری با کد/آزمون‌های قبلی. */
    public AdmissionDTO(Long patientId, Long bedId, String admissionReason) {
        this(patientId, bedId, admissionReason, null);
    }
}
