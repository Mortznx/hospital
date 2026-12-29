package com.morteza.hospital.dto;

import com.morteza.hospital.dto.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChangePasswordDTO(
        @NotBlank String oldPassword,
        @NotBlank @Size(max = 72) String newPassword,
        @NotBlank String confirmPassword) {

    @Override
    public String toString() {
        return "ChangePasswordDTO[***]";
    }
}