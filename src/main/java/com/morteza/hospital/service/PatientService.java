package com.morteza.hospital.service;

import com.morteza.hospital.dto.PatientDTO;
import com.morteza.hospital.dto.PatientRegistrationResult;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.mapper.PatientMapper;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class PatientService {

    private final PatientRepository patientRepository;
    private final PatientMapper patientMapper;
    private final AdmissionRepository admissionRepository;

    public PatientService(PatientRepository patientRepository,
                          PatientMapper patientMapper,
                          AdmissionRepository admissionRepository) {
        this.patientRepository = patientRepository;
        this.patientMapper = patientMapper;
        this.admissionRepository = admissionRepository;
    }

    // ---------- ثبت و ویرایش ----------

    /**
     * ثبت بیمار.
     * <p>
     * اگر این کد ملی از قبل وجود داشته باشد:
     * <ul>
     *   <li>پرونده <b>فعال</b> باشد → خطای تکراری (باید پرونده‌ی همان بیمار باز شود).</li>
     *   <li>پرونده <b>غیرفعال</b> باشد (مثلاً بعد از ترخیص) → همان پرونده دوباره فعال می‌شود،
     *       هیچ رکورد تکراری ساخته نمی‌شود و اطلاعات قبلی (کد بیمار، سابقه، صورت‌حساب‌ها) می‌ماند.
     *       صورت‌حساب مراجعه‌ی قبلی بسته/پرداخت‌شده است، پس «باز کردن صورت‌حساب بیمار»
     *       برایش صورت‌حساب تازه می‌سازد.</li>
     * </ul>
     */
    @Transactional
    public PatientRegistrationResult registerPatient(PatientDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        Optional<Patient> existing = patientRepository.findByNationalId(dto.nationalId());
        if (existing.isPresent()) {
            Patient patient = existing.get();
            if (patient.isActive()) {
                throw new DuplicateResourceException(
                        "این کد ملی قبلاً ثبت شده است؛ از فهرست بیماران پرونده‌ی همان بیمار را باز کنید.");
            }
            patient.activate();   // مراجعه‌ی تازه‌ی بیمارِ ترخیص‌شده روی همان پرونده
            return new PatientRegistrationResult(patient, true);
        }
        Patient patient = patientMapper.toEntity(dto, generateNextPatientCode());
        try {
            return new PatientRegistrationResult(patientRepository.save(patient), false);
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
        return patientRepository.findWardPatients(departmentId, LocalDateTime.now(), pageable);
    }

    /** جست‌وجوی همان مجموعه‌ی بخش‌محور بر اساس نام/نام خانوادگی. */
    public Page<Patient> searchWardPatients(Long departmentId, String query, Pageable pageable) {
        Ids.require(departmentId, "departmentId");
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("query must not be blank");
        }
        return patientRepository.searchWardPatients(departmentId, LocalDateTime.now(), query.trim(), pageable);
    }

    /**
     * بیمارانِ یک پرستار: فقط بیمارانی که بستریِ فعالشان به این پرستار سپرده شده است.
     * جست‌وجو (q) اختیاری است و روی نام/نام خانوادگی/کد بیمار اعمال می‌شود.
     */
    public Page<Patient> getNursePatients(Long nurseId, String query, Pageable pageable) {
        Ids.require(nurseId, "nurseId");
        String q = (query == null) ? null : query.trim();
        return patientRepository.findNursePatients(nurseId, q, pageable);
    }

    // ---------- فعال/غیرفعال ----------

    /**
     * «پایان مراجعه»: پرونده‌ی بیمار بعد از ترخیص <b>غیرفعال</b> می‌شود تا از شمارش
     * «بیماران فعال» و از فهرست‌های فعال بیرون برود (سابقه، صورت‌حساب‌ها و پرداخت‌هایش می‌مانند).
     * <p>
     * تنها استثنا: اگر هنوز <b>بستریِ فعال</b> دیگری داشته باشد (داده‌ی تکراری) فعال می‌ماند؛
     * نوبتِ آینده مانع غیرفعال‌شدن نیست (نوبت‌های موجود با پرونده‌ی غیرفعال هم قابل
     * تأیید/انجام‌اند؛ فقط ثبت نوبتِ تازه نیاز به فعال‌کردن پرونده دارد).
     * <p>
     * این متد از **هر دو** مسیر ترخیص صدا زده می‌شود: صفحه‌ی صورت‌حساب
     * (`InvoiceService.dischargePatient`) و صفحه‌ی بستری (`AdmissionService.dischargePatient`).
     */
    @Transactional
    public void deactivateIfOutOfCare(Long patientId) {
        Patient patient = getPatientById(Ids.require(patientId, "patientId"));
        if (admissionRepository.existsByPatientIdAndStatus(patient.getId(), AdmissionStatus.ADMITTED)) {
            return;   // هنوز بستریِ فعال دارد (فقط در داده‌ی تکراری ممکن است)
        }
        patient.deactivate();
    }

    @Transactional
    public void deactivatePatient(Long id) {
        getPatientById(id).deactivate();
    }

    @Transactional
    public void activatePatient(Long id) {
        getPatientById(id).activate();
    }
}