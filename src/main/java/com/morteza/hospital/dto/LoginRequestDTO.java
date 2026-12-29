package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequestDTO(
        @NotBlank @Size(max = 50) String username,
        @NotBlank @Size(max = 72) String password) {

    @Override
    public String toString() {
        return "LoginRequestDTO[username=" + username + ", password=***]";
    }
}