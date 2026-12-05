package com.morteza.hospital.dto;

import com.morteza.hospital.enums.AppointmentStatus;

import java.time.LocalDateTime;

public record AppointmentDTO(
        Long id,
        String patientName,
        String doctorName,
        LocalDateTime appointmentDateTime,
        AppointmentStatus status,
        // --- اضافه‌شده برای صفحه‌ی جزئیات ---
        Long patientId,
        Long doctorId,
        String reason,
        String cancellationReason,
        LocalDateTime createdAt) {
}