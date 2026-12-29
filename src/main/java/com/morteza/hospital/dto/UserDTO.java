package com.morteza.hospital.dto;

import com.morteza.hospital.enums.UserRole;
import java.time.LocalDateTime;

//
public record UserDTO(Long id, String username, UserRole role, boolean enabled,
                      LocalDateTime createdAt, Long doctorId, String doctorName,
                      Long departmentId, String departmentName) {
}