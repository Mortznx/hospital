package com.morteza.hospital.dto;

import com.morteza.hospital.enums.BedStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BedDTO(
        Long id,
        @NotBlank @Size(max = 10) String bedNumber,
        @NotNull Long roomId,
        // فقط خروجی
        String roomNumber,
        /* فقط خروجی: بخشِ اتاقِ این تخت (مبنای فیلتر پرستاران در فرم بستری) */
        Long departmentId,
        String departmentName,
        BedStatus status) {
}