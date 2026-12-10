package com.morteza.hospital.service;

import com.morteza.hospital.dto.PatientDTO;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.enums.AdmissionStatus;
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
    private final PatientMapper patientMapper;

    public PatientService(PatientRepository patientRepository,PatientMapper patientMapper) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
    }

    // ---------- ثبت و ویرایش ----------

    @Transactional
    public Patient registerPatient(PatientDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        if (patientRepository.existsByNationalId(dto.nationalId())) {
            throw new DuplicateResourceException("a patient with this national id already exists");
        }
        Patient patient = patientMapper.toEntity(dto, generateNextPatientCode());
        try {
            return patientRepository.save(patient);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("national id or patient code already exists");
        }
    }

    private String generateNextPatientCode() {
        String max = patientRepository.findMaxGeneratedPatientCode().orElse("P-000000");
        long next;
        try {
            next = Long.parseLong(max.substring(2)) + 1;
        } catch (NumberFormatException e) {
            next = 1;
        }
        return String.format("P-%06d", next);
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

    /** بیماران «بخش» برای حساب پذیرش متصل به همان بخش (بستری فعلی + هر نوبت با پزشکان بخش). */
    public Page<Patient> getWardPatients(Long departmentId, Pageable pageable) {
        Ids.require(departmentId, "departmentId");
        return patientRepository.findWardPatients(departmentId, AdmissionStatus.ADMITTED, pageable);
    }

    /** جست‌وجوی همان مجموعه‌ی بخش‌محور بر اساس نام/نام خانوادگی. */
    public Page<Patient> searchWardPatients(Long departmentId, String query, Pageable pageable) {
        Ids.require(departmentId, "departmentId");
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        return patientRepository.searchWardPatients(departmentId, AdmissionStatus.ADMITTED, query.trim(), pageable);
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