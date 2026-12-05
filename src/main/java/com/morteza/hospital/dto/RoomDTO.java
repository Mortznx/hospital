package com.morteza.hospital.dto;

import com.morteza.hospital.enums.RoomType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RoomDTO(
        Long id,
        @NotBlank @Size(max = 20) String roomNumber,
        @NotNull Long departmentId,
        @NotNull Integer floor,
        @NotNull RoomType roomType,
        // فقط خروجی
        String departmentName) {

    public static RoomDTO empty() {
        return new RoomDTO(null, null, null, null, null, null);
    }
}