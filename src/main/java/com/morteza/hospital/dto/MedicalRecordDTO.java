package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotNull;

public record MedicalRecordDTO(
        @NotNull Long patientId,
        Long doctorId,
        Long appointmentId,       
        String symptoms,
        String medicalHistory,
        String diagnosis,          
        String doctorNotes) {     
}