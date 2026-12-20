package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import com.morteza.hospital.dto.*;
public record DepartmentDTO(
        Long id,
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @Size(max = 15) String phoneNumber,
        Boolean active) {
}