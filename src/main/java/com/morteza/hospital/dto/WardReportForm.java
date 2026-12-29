package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WardReportForm(
        @NotNull Long patientId,

        @NotBlank(message = "علائم بیمار را بنویسید.")
        @Size(max = 4000, message = "علائم حداکثر ۴۰۰۰ کاراکتر است.")
        String symptoms,

        @Size(max = 4000, message = "توضیحات حداکثر ۴۰۰۰ کاراکتر است.")
        String notes) {

    public static WardReportForm empty(Long patientId) {
        return new WardReportForm(patientId, null, null);
    }
}
