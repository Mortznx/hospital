package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.DoctorDTO;
import com.morteza.hospital.entity.Doctor;
import org.springframework.stereotype.Component;

@Component
public class DoctorMapper {

    public DoctorDTO toDto(Doctor d) {
        return new DoctorDTO(
                d.getId(), d.getMedicalCode(), d.getFirstName(), d.getLastName(),
                d.getSpecialization(), d.getVisitFee(), d.getDepartment().getId(),
                d.getNationalId(), d.getPhoneNumber(), d.getBirthDate(),
                d.getGender(), d.getAddress(),
                d.getDepartment().getName(), d.isActive());
    }
}