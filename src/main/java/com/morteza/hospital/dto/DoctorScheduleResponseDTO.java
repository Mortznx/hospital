package com.morteza.hospital.dto;

import com.morteza.hospital.dto.*;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

public record DoctorScheduleResponseDTO(
        Long id, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime,
        LocalDate validFrom, LocalDate validUntil, boolean active) {
}