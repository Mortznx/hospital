package com.morteza.hospital.dto;

import com.morteza.hospital.enums.Gender;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DoctorDTO(
        Long id,
        @Size(max = 20) String medicalCode,
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @NotBlank @Size(max = 100) String specialization,
        @NotNull @DecimalMin("0.0") @Digits(integer = 10, fraction = 2) BigDecimal visitFee,
        @NotNull Long departmentId,
        // --- اضافه‌شده (توضیح در انتها) ---
        @Pattern(regexp = "\\d{10}", message = "nationalId must be exactly 10 digits") String nationalId,
        @Size(max = 15) String phoneNumber,
        @PastOrPresent LocalDate birthDate,
        Gender gender,
        @Size(max = 255) String address,
        String departmentName,
        Boolean active) {

        public static DoctorDTO empty() {
            return new DoctorDTO(null, null, null, null, null, null, null,
                    null, null, null, null, null, null, null);
    }

}