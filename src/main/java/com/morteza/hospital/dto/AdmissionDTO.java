package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;


public record AdmissionDTO(
        @NotNull Long patientId,
        @NotNull Long bedId,
        @NotBlank @Size(max = 500) String admissionReason,
        Long nurseId) {

    public AdmissionDTO(Long patientId, Long bedId, String admissionReason) {
        this(patientId, bedId, admissionReason, null);
    }
}
