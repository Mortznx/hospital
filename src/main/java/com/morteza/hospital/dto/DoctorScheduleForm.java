package com.morteza.hospital.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** One form creates one schedule row per selected day (e.g. Saturday to Wednesday, 08:00 to 14:00). */
public record DoctorScheduleForm(
        @NotEmpty List<DayOfWeek> days,
        @NotNull LocalTime startTime,
        @NotNull LocalTime endTime,
        @NotNull LocalDate validFrom,
        LocalDate validUntil) {

    public static DoctorScheduleForm empty() {
        return new DoctorScheduleForm(new ArrayList<>(), null, null, LocalDate.now(), null);
    }
}