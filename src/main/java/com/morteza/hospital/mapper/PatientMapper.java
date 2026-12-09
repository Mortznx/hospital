package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.PatientDTO;
import com.morteza.hospital.entity.Patient;
import org.springframework.stereotype.Component;

@Component
public class PatientMapper {

    public PatientDTO toDto(Patient p) {
        return new PatientDTO(
                p.getId(), p.getPatientCode(), p.getFirstName(), p.getLastName(),
                p.getNationalId(), p.getPhoneNumber(), p.getBirthDate(), p.getGender(),
                p.getBloodType(), p.getAddress(), p.getEmergencyContact(),
                p.getFatherName(), p.getMaritalStatus(), p.getBirthPlace(), p.getCompanionName(),
                p.isActive());
    }

    /** فقط برای ثبت بیمار جدید؛ سازنده‌ی Entity اعتبارسنجی را انجام می‌دهد. */
    public Patient toEntity(PatientDTO dto) {
        return toEntity(dto, dto.patientCode());
    }

    /** ثبت با کد تولیدشده توسط سیستم؛ patientCode ورودی DTO نادیده گرفته می‌شود. */
    public Patient toEntity(PatientDTO dto, String patientCode) {
        Patient patient = new Patient(
                dto.firstName(), dto.lastName(), dto.nationalId(),
                dto.phoneNumber(), dto.birthDate(), dto.gender(), dto.address(),
                patientCode, dto.bloodType(), dto.emergencyContact());
        patient.updateProfileInfo(
                dto.fatherName(), dto.maritalStatus(), dto.birthPlace(), dto.companionName());
        return patient;
    }
}