package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** فرم ثبت «گزارش» (فقط افزودن؛ بدون ویرایش). */
public record MedicalRecordReportForm(
        @NotBlank(message = "علائم بیمار را بنویسید.")
        @Size(max = 4000, message = "علائم حداکثر ۴۰۰۰ کاراکتر است.")
        String symptoms,

        @Size(max = 4000, message = "توضیحات حداکثر ۴۰۰۰ کاراکتر است.")
        String notes) {

    public static MedicalRecordReportForm empty() {
        return new MedicalRecordReportForm(null, null);
    }
}