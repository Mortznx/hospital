package com.morteza.hospital.dto;


public record NurseOptionDTO(Long id,
                             String fullName,
                             String licenseNumber,
                             Long departmentId,
                             String departmentName) {
}
