package com.morteza.hospital.dto;

import com.morteza.hospital.entity.Patient;


public record PatientRegistrationResult(Patient patient, boolean reactivated) {
}
