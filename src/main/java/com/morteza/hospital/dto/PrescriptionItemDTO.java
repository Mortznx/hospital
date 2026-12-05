package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PrescriptionItemDTO(
        @NotNull Long medicineId,
        @NotBlank @Size(max = 100) String dosage,
        @NotBlank @Size(max = 100) String frequency,
        @Size(max = 100) String duration,
        @NotNull @Positive Integer quantity,
        @Size(max = 500) String instructions) {
}