package com.morteza.hospital.dto;

import com.morteza.hospital.enums.AdmissionStatus;

import java.time.Duration;
import java.time.LocalDateTime;

public record AdmissionResponseDTO(
        Long id,
        Long patientId,
        String patientName,
        String patientCode,
        Long bedId,
        String bedNumber,
        String roomNumber,
        LocalDateTime admissionDate,
        LocalDateTime dischargeDate,
        String admissionReason,
        AdmissionStatus status,
        Duration stayDuration,
        Long nurseId,
        String nurseName) {
}