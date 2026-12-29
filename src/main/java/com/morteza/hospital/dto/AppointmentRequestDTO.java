package com.morteza.hospital.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.morteza.hospital.dto.*;
import java.time.LocalDateTime;

public record AppointmentRequestDTO(
        @NotNull Long patientId,
        @NotNull Long doctorId,
        @NotNull @Future LocalDateTime appointmentDateTime,
        @NotBlank @Size(max = 500) String reason) {
}