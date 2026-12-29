package com.morteza.hospital.dto;

import com.morteza.hospital.enums.BedStatus;


public record RoomBedDTO(
        Long id,
        String bedNumber,
        BedStatus status,
        Long admissionId,
        Long patientId,
        String patientName,
        String patientCode) {
}