package com.morteza.hospital.dto;

import com.morteza.hospital.dto.*;
import com.morteza.hospital.enums.MedicineType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record MedicineDTO(
        Long id,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description,
        @NotBlank @Size(max = 30) String unit,
        @NotNull @Min(1900) @Max(2200) Integer manufactureYear,
        @NotNull @PositiveOrZero Integer stockQuantity,
        @NotNull MedicineType medicineType,
        @NotNull(message = "قیمت دارو الزامی است")
        @DecimalMin(value = "0.00", message = "قیمت نمی‌تواند منفی باشد")
        @Digits(integer = 10, fraction = 2, message = "حداکثر ۱۰ رقم صحیح و ۲ رقم اعشار")
        BigDecimal price,
        Boolean active) {
}
