package com.morteza.hospital.service;

import com.morteza.hospital.dto.PatientDTO;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    // ---------- ثبت و ویرایش ----------

    @Transactional
    public Patient registerPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("patient must not be null");
        }
        if (patientRepository.existsByNationalId(patient.getNationalId())) {
            throw new DuplicateResourceException("a patient with this national id already exists");
        }
        if (patientRepository.findByPatientCode(patient.getPatientCode()).isPresent()) {
            throw new DuplicateResourceException("a patient with this patient code already exists");
        }
        try {
            return patientRepository.save(patient);
        } catch (DataIntegrityViolationException e) {
            // دو درخواست هم‌زمان از چک بالا رد شده‌اند؛ unique دیتابیس آخرین سد است
            throw new DuplicateResourceException("national id or patient code already exists");
        }
    }

    /** فقط فیلدهای قابل‌ویرایش اعمال می‌شود؛ کد ملی و کد بیمار تغییر نمی‌کنند. */
    @Transactional
    public Patient updatePatient(Long id, PatientDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        Patient existing = getPatientById(id);
        existing.updatePersonalInfo(
                dto.firstName(), dto.lastName(),
                dto.phoneNumber(), dto.birthDate(),
                dto.gender(), dto.address());
        existing.updatePatientInfo(dto.bloodType(), dto.emergencyContact() , dto.fatherName(), dto.maritalStatus(), dto.birthPlace(), dto.companionName());
        return existing; // dirty checking
    }

    // ---------- جست‌وجو ----------

    public Patient getPatientById(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient", id));
    }

    public Patient getPatientByNationalId(String nationalId) {
        return patientRepository.findByNationalId(nationalId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient with national id", "***"));
    }

    public List<Patient> searchPatients(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        return patientRepository.findByLastNameContainingIgnoreCase(query.trim());
    }

    public Page<Patient> getAllPatients(Pageable pageable) {
        return patientRepository.findAll(pageable);
    }

    // ---------- فعال/غیرفعال ----------

    @Transactional
    public void deactivatePatient(Long id) {
        getPatientById(id).deactivate();
    }

    @Transactional
    public void activatePatient(Long id) {
        getPatientById(id).activate();
    }
}