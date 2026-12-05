package com.morteza.hospital.service;

import com.morteza.hospital.dto.PrescriptionItemDTO;
import com.morteza.hospital.entity.MedicalRecord;
import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.entity.Prescription;
import com.morteza.hospital.entity.PrescriptionItem;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.MedicalRecordRepository;
import com.morteza.hospital.repository.MedicineRepository;
import com.morteza.hospital.repository.PrescriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final MedicineRepository medicineRepository;

    public PrescriptionService(PrescriptionRepository prescriptionRepository,
                               MedicalRecordRepository medicalRecordRepository,
                               MedicineRepository medicineRepository) {
        this.prescriptionRepository = prescriptionRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.medicineRepository = medicineRepository;
    }

    @Transactional
    public Prescription createPrescription(Long medicalRecordId) {
        MedicalRecord record = medicalRecordRepository.findById(Ids.require(medicalRecordId, "medicalRecordId"))
                .orElseThrow(() -> new ResourceNotFoundException("MedicalRecord", medicalRecordId));
        return prescriptionRepository.save(new Prescription(record, null));
    }

    @Transactional
    public Prescription addMedicine(Long prescriptionId, PrescriptionItemDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        Prescription prescription = getPrescriptionById(prescriptionId);
        Medicine medicine = medicineRepository.findById(Ids.require(dto.medicineId(), "medicineId"))
                .orElseThrow(() -> new ResourceNotFoundException("Medicine", dto.medicineId()));

        // سازنده فعال بودن دارو و مثبت بودن تعداد را بررسی می‌کند؛
        // addItem نهایی نبودن نسخه را. با cascade همراه نسخه ذخیره می‌شود.
        prescription.addItem(new PrescriptionItem(medicine, dto.dosage(), dto.frequency(),
                dto.duration(), dto.quantity(), dto.instructions()));
        return prescription;
    }

    @Transactional
    public void removeMedicine(Long prescriptionId, Long itemId) {
        Prescription prescription = getPrescriptionById(prescriptionId);
        PrescriptionItem item = prescription.getItems().stream()
                .filter(i -> i.getId().equals(Ids.require(itemId, "itemId")))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("PrescriptionItem", itemId));
        prescription.removeItem(item);
    }

    /** اضافه‌ی من: بدون این متد، هیچ نسخه‌ای هرگز نهایی نمی‌شود. */
    @Transactional
    public Prescription finalizePrescription(Long id) {
        Prescription prescription = getPrescriptionById(id);
        prescription.finalizePrescription();
        return prescription;
    }

    public Prescription getPrescriptionById(Long id) {
        return prescriptionRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Prescription", id));
    }

    public List<Prescription> getPrescriptionsByMedicalRecord(Long recordId) {
        if (medicalRecordRepository.findById(Ids.require(recordId, "recordId")).isEmpty()) {
            throw new ResourceNotFoundException("MedicalRecord", recordId);
        }
        return prescriptionRepository.findByMedicalRecordId(recordId);
    }
}