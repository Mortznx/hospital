package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.PrescriptionItemResponseDTO;
import com.morteza.hospital.dto.PrescriptionListItem;
import com.morteza.hospital.dto.PrescriptionResponseDTO;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.entity.PrescriptionItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PrescriptionMapper {

    public PrescriptionResponseDTO toResponse(Prescription p) {
        var record = p.getMedicalRecord();
        var patient = record.getPatient();
        List<PrescriptionItemResponseDTO> items = p.getItems().stream().map(this::toItem).toList();
        return new PrescriptionResponseDTO(
                p.getId(), record.getId(),
                patient.getFullName(), patient.getPatientCode(),
                record.getDoctor().getFullName(),
                p.getPrescriptionDate(), p.getNotes(), p.isFinalized(),
                p.isPrinted(), p.getPrintedAt(), p.getPrintedBy(), items);
    }

    public PrescriptionListItem toListItem(Prescription p) {
        var record = p.getMedicalRecord();
        var patient = record.getPatient();
        return new PrescriptionListItem(
                p.getId(), record.getId(),
                patient.getFullName(), patient.getPatientCode(),
                record.getDoctor().getFullName(),
                p.getPrescriptionDate(), p.getItems().size(), p.isPrinted());
    }

    private PrescriptionItemResponseDTO toItem(PrescriptionItem i) {
        Medicine m = i.getMedicine();
        return new PrescriptionItemResponseDTO(
                i.getId(), m.getId(), m.getName(),
                m.getMedicineType() == null ? null : m.getMedicineType().name(),
                m.getUnit(), i.getQuantity(), i.getInstructions());
    }
}
