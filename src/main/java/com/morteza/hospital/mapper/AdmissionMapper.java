package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.AdmissionResponseDTO;
import com.morteza.hospital.entity.Admission;
import com.morteza.hospital.entity.Bed;
import org.springframework.stereotype.Component;

@Component
public class AdmissionMapper {

    public AdmissionResponseDTO toResponse(Admission a) {
        Bed bed = a.getBed();
        return new AdmissionResponseDTO(
                a.getId(), a.getPatient().getId(), a.getPatient().getFullName(), a.getPatient().getPatientCode(),
                bed.getId(), bed.getBedNumber(), bed.getRoom().getRoomNumber(),
                a.getAdmissionDate(), a.getDischargeDate(), a.getAdmissionReason(),
                a.getStatus(), a.getStayDuration(),
                (a.getNurse() != null) ? a.getNurse().getId() : null,
                (a.getNurse() != null) ? a.getNurse().getFullName() : null);
    }
}