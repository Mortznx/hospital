package com.morteza.hospital.dto;

import java.time.LocalDate;

public record AdmissionReport(LocalDate startDate, LocalDate endDate,
                              long admissions, long discharges, long currentlyAdmitted) {
}