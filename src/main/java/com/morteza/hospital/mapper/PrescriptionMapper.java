package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.PrescriptionItemResponseDTO;
import com.morteza.hospital.dto.PrescriptionResponseDTO;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.entity.PrescriptionItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PrescriptionMapper {

    public PrescriptionResponseDTO toResponse(Prescription p) {
        List<PrescriptionItemResponseDTO> items = p.getItems().stream().map(this::toItem).toList();
        return new PrescriptionResponseDTO(
                p.getId(), p.getMedicalRecord().getId(),
                p.getMedicalRecord().getPatient().getFullName(),
                p.getPrescriptionDate(), p.getNotes(), p.isFinalized(), items);
    }

    private PrescriptionItemResponseDTO toItem(PrescriptionItem i) {
        Medicine m = i.getMedicine();
        return new PrescriptionItemResponseDTO(
                i.getId(), m.getId(), m.getName(), m.getUnit(),
                i.getDosage(), i.getFrequency(), i.getDuration(), i.getQuantity(), i.getInstructions());
    }
}