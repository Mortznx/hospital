package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.PrescriptionItemResponseDTO;
import com.morteza.hospital.dto.PrescriptionListItem;
import com.morteza.hospital.dto.PrescriptionResponseDTO;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.entity.PrescriptionItem;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class PrescriptionMapper {

    public PrescriptionResponseDTO toResponse(Prescription p) {
        var record = p.getMedicalRecord();
        var patient = record.getPatient();
        List<PrescriptionItemResponseDTO> items = p.getItems().stream().map(this::toItem).toList();
        BigDecimal totalAmount = items.stream()
                .map(PrescriptionItemResponseDTO::totalPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new PrescriptionResponseDTO(
                p.getId(), record.getId(),
                patient.getFullName(), patient.getPatientCode(),
                record.getDoctor().getFullName(),
                p.getPrescriptionDate(), p.getNotes(), p.isFinalized(),
                p.isPrinted(), p.getPrintedAt(), p.getPrintedBy(), items, totalAmount);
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
        BigDecimal unitPrice = m.getPrice() == null ? BigDecimal.ZERO : m.getPrice();
        return new PrescriptionItemResponseDTO(
                i.getId(), m.getId(), m.getName(),
                m.getMedicineType() == null ? null : m.getMedicineType().name(),
                m.getUnit(), i.getQuantity(), i.getInstructions(),
                unitPrice, unitPrice.multiply(BigDecimal.valueOf(i.getQuantity())));
    }
}
