package com.morteza.hospital.dto;

import com.morteza.hospital.enums.MedicineType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record MedicineDTO(
        Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        @NotBlank @Size(max = 30) String unit,
        @NotNull @Min(1900) @Max(2200) Integer manufactureYear,
        @NotNull @PositiveOrZero Integer stockQuantity,
        @NotNull MedicineType medicineType,
        Boolean active) {
}
