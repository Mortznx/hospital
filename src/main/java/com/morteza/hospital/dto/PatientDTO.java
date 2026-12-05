package com.morteza.hospital.dto;

import com.morteza.hospital.enums.Gender;
import com.morteza.hospital.enums.MaritalStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record PatientDTO(
        Long id,
        @Size(max = 20) String patientCode,
        @NotBlank @Size(max = 50) String firstName,
        @NotBlank @Size(max = 50) String lastName,
        @Pattern(regexp = "\\d{10}", message = "nationalId must be exactly 10 digits") String nationalId,
        @Size(max = 15) String phoneNumber,
        @PastOrPresent LocalDate birthDate,
        Gender gender,
        @Pattern(regexp = "(A|B|AB|O)[+-]", message = "bloodType must be A, B, AB or O with + or -") String bloodType,
        // --- اضافه‌شده (توضیح در انتها) ---
        @Size(max = 255) String address,
        @Size(max = 15) String emergencyContact,        
        @Size(max = 50) String fatherName,
        MaritalStatus maritalStatus,
        @Size(max = 100) String birthPlace,
        @Size(max = 100) String companionName,
        Boolean active) {

                public static PatientDTO empty() {
                        return new PatientDTO(null, null, null, null, null, null, null, null,
                                null, null, null, null, null, null, null, null);
                }
}