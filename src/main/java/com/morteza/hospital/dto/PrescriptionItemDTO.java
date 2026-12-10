package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** یک قلم داروی تجویزشده در فرم ثبت پرونده. */
public record PrescriptionItemDTO(
        @NotNull Long medicineId,
        @NotNull @Positive Integer quantity,
        @NotBlank @Size(max = 500) String instructions) {
}
