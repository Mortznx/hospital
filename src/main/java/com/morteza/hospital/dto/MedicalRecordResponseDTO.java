package com.morteza.hospital.dto;

import com.morteza.hospital.dto.*;
import java.time.LocalDateTime;

public record MedicalRecordResponseDTO(
        Long id,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        Long appointmentId,
        LocalDateTime visitDate,
        String symptoms,
        String medicalHistory,
        String diagnosis,
        String doctorNotes) {
}