package com.morteza.hospital.dto;

import java.math.BigDecimal;
import com.morteza.hospital.dto.*;

public record DashboardDTO(
        long patientCount,
        long doctorCount,
        long todayAppointmentCount,
        long activeAdmissionCount,
        long availableBedCount,
        BigDecimal totalRevenue) {
}