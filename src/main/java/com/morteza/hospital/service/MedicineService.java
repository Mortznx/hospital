package com.morteza.hospital.service;

import com.morteza.hospital.entity.Medicine;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.MedicineRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class MedicineService {

    private final MedicineRepository medicineRepository;

    public MedicineService(MedicineRepository medicineRepository) {
        this.medicineRepository = medicineRepository;
    }

    @Transactional
    public Medicine createMedicine(Medicine medicine) {
        if (medicine == null) {
            throw new IllegalArgumentException("medicine must not be null");
        }
        if (medicineRepository.existsByName(medicine.getName())) {
            throw new DuplicateResourceException("a medicine with this name already exists");
        }
        try {
            return medicineRepository.save(medicine);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a medicine with this name already exists");
        }
    }

    @Transactional
    public Medicine updateMedicine(Long id, Medicine medicine) {
        if (medicine == null) {
            throw new IllegalArgumentException("medicine must not be null");
        }
        Medicine existing = getMedicineById(id);
        String newName = medicine.getName();
        if (!existing.getName().equals(newName) && medicineRepository.existsByName(newName)) {
            throw new DuplicateResourceException("a medicine with this name already exists");
        }
        existing.updateMedicineInfo(newName, medicine.getDescription(), medicine.getUnit(),
                medicine.getManufactureYear(), medicine.getStockQuantity(), medicine.getMedicineType(),
                medicine.getPrice());
        try {
            return medicineRepository.saveAndFlush(existing);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a medicine with this name already exists");
        }
    }

    public Medicine getMedicineById(Long id) {
        return medicineRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Medicine", id));
    }

    public List<Medicine> searchMedicines(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return medicineRepository.findByNameContainingIgnoreCase(name.trim());
    }

    public List<Medicine> getActiveMedicines() {
        return medicineRepository.findByActiveTrue();
    }

    @Transactional
    public void deactivateMedicine(Long id) {
        getMedicineById(id).deactivate();
    }

    /** اضافه‌ی من: بدون آن داروی غیرفعال‌شده را نمی‌شود دوباره فعال کرد. */
    @Transactional
    public void activateMedicine(Long id) {
        getMedicineById(id).activate();
    }

    public List<Medicine> getAllMedicines() {
        return medicineRepository.findAll();
    }
}