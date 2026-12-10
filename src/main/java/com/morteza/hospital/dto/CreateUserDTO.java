package com.morteza.hospital.dto;

import com.morteza.hospital.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserDTO(
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(max = 72) String password,
        @NotBlank String confirmPassword,
        @NotNull UserRole role,
        Long doctorId,             // required when role is DOCTOR
        Long departmentId) {      // optional; RECEPTIONIST only (null = global / whole hospital)

    public static CreateUserDTO empty() {
        return new CreateUserDTO(null, null, null, null, null, null);
    }

    /** Never print passwords in logs. */
    @Override
    public String toString() {
        return "CreateUserDTO[username=" + username + ", role=" + role + "]";
    }
}