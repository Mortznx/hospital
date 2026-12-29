package com.morteza.hospital.dto;

import com.morteza.hospital.enums.BedStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BedDTO(
        Long id,
        @NotBlank @Size(max = 10) String bedNumber,
        @NotNull Long roomId,
        String roomNumber,
        Long departmentId,
        String departmentName,
        BedStatus status) {
}