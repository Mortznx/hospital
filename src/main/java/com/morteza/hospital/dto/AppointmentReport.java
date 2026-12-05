package com.morteza.hospital.dto;

import com.morteza.hospital.enums.AppointmentStatus;

import java.time.LocalDate;
import java.util.Map;

public record AppointmentReport(LocalDate startDate, LocalDate endDate,
                                long totalAppointments,
                                Map<AppointmentStatus, Long> countByStatus) {
}