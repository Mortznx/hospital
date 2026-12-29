package com.morteza.hospital.dto;

import java.time.LocalDate;
import com.morteza.hospital.dto.*;
public record AdmissionReport(LocalDate startDate, LocalDate endDate,
                              long admissions, long discharges, long currentlyAdmitted) {
}