package com.morteza.hospital.service;

import com.morteza.hospital.dto.NurseDTO;
import com.morteza.hospital.dto.NurseOptionDTO;
import com.morteza.hospital.entity.Department;
import com.morteza.hospital.entity.Nurse;
import com.morteza.hospital.entity.User;
import com.morteza.hospital.enums.AdmissionStatus;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.AdmissionRepository;
import com.morteza.hospital.repository.NurseRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * مدیریت پرستارها و دامنه‌ی دسترسی آن‌ها.
 * <p>
 * قاعده‌های اصلی:
 * <ul>
 *   <li>پرستار یک حساب کاربری با نقش {@code NURSE} دارد (ساخته‌شده توسط مدیر).</li>
 *   <li>پرستار فقط بیمارانی را می‌بیند که <b>پرستار مسئول بستریِ فعال</b>ی آن‌هاست.</li>
 *   <li>هنگام بستری، پرستار باید از بخشِ همان تخت باشد.</li>
 * </ul>
 */
@Service
@Transactional(readOnly = true)
public class NurseService {

    private final NurseRepository nurseRepository;
    private final UserService userService;
    private final DepartmentService departmentService;
    private final AdmissionRepository admissionRepository;

    public NurseService(NurseRepository nurseRepository, UserService userService,
                        DepartmentService departmentService, AdmissionRepository admissionRepository) {
        this.nurseRepository = nurseRepository;
        this.userService = userService;
        this.departmentService = departmentService;
        this.admissionRepository = admissionRepository;
    }

    // ---------- خواندن ----------

    public List<Nurse> getAllNurses() {
        return nurseRepository.findAllByOrderByLastNameAscFirstNameAsc();
    }

    public List<Nurse> getActiveNurses() {
        return nurseRepository.findByActiveTrueOrderByLastNameAscFirstNameAsc();
    }

    /** پرستارانِ فعالِ یک بخش — گزینه‌های فرم بستری. */
    public List<Nurse> getActiveNursesOfDepartment(Long departmentId) {
        if (departmentId == null) {
            return List.of();
        }
        return nurseRepository.findByDepartmentIdAndActiveTrueOrderByLastNameAscFirstNameAsc(departmentId);
    }

    /** گزینه‌های انتخابی پرستار (فعال) برای فرم بستری — همه‌ی بخش‌ها با شناسه‌ی بخش. */
    public List<NurseOptionDTO> getActiveNurseOptions() {
        return getActiveNurses().stream().map(NurseService::toOption).toList();
    }

    /** گزینه‌های انتخابی پرستار (فعال) محدود به یک بخش. */
    public List<NurseOptionDTO> getActiveNurseOptionsOfDepartment(Long departmentId) {
        return getActiveNursesOfDepartment(departmentId).stream().map(NurseService::toOption).toList();
    }

    private static NurseOptionDTO toOption(Nurse nurse) {
        Department department = nurse.getDepartment();
        return new NurseOptionDTO(nurse.getId(), nurse.getFullName(), nurse.getLicenseNumber(),
                (department != null) ? department.getId() : null,
                (department != null) ? department.getName() : null);
    }

    public Nurse getNurseById(Long id) {
        return nurseRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Nurse", id));
    }

    /** پرستارِ متصل به این نام کاربری؛ اگر کاربر پرستار نباشد {@code null}. */
    public Nurse findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return nurseRepository.findByUserUsername(username).orElse(null);
    }

    /**
     * شناسه‌ی پرستارِ کاربر واردشده؛ برای کاربران غیرپرستار {@code null}.
     * مبنای محدودکردن فهرست بیماران به «بیماران خودِ پرستار».
     */
    public Long nurseIdOf(String username) {
        Nurse nurse = findByUsername(username);
        return nurse == null ? null : nurse.getId();
    }

    /** آیا این پرستار، پرستارِ مسئولِ بستریِ فعالِ این بیمار است؟ */
    public boolean isNurseOfPatient(Long nurseId, Long patientId) {
        if (nurseId == null || patientId == null) {
            return false;
        }
        return admissionRepository.existsByPatientIdAndNurseIdAndStatus(
                patientId, nurseId, AdmissionStatus.ADMITTED);
    }

    // ---------- نوشتن ----------

    /** ساخت پرستار = ساخت حساب کاربری + پروفایل، در یک تراکنش. */
    @Transactional
    public Nurse createNurse(NurseDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("nurse must not be null");
        }
        if (dto.username() == null || dto.username().isBlank()) {
            throw new IllegalArgumentException("نام کاربری پرستار الزامی است.");
        }
        if (dto.password() == null || dto.password().length() < 6) {
            throw new IllegalArgumentException("رمز عبور باید حداقل ۶ نویسه باشد.");
        }
        if (nurseRepository.existsByNationalId(dto.nationalId())) {
            throw new DuplicateResourceException("پرستاری با این کد ملی قبلاً ثبت شده است.");
        }
        if (nurseRepository.existsByLicenseNumber(dto.licenseNumber())) {
            throw new DuplicateResourceException("این شماره نظام پرستاری قبلاً ثبت شده است.");
        }
        Department department = departmentService.getDepartmentById(dto.departmentId());

        User user = userService.createUser(dto.username().trim(), dto.password(), UserRole.NURSE);
        user.linkDepartment(department);

        try {
            return nurseRepository.save(new Nurse(user, dto.firstName(), dto.lastName(),
                    dto.nationalId(), dto.phoneNumber(), dto.licenseNumber(),
                    department, dto.shift()));
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("کد ملی یا شماره نظام پرستاری تکراری است.");
        }
    }

    @Transactional
    public Nurse updateNurse(Long id, NurseDTO dto) {
        Nurse nurse = getNurseById(id);
        if (dto == null) {
            throw new IllegalArgumentException("nurse must not be null");
        }
        if (!nurse.getNationalId().equals(dto.nationalId())
                && nurseRepository.existsByNationalId(dto.nationalId())) {
            throw new DuplicateResourceException("پرستاری با این کد ملی قبلاً ثبت شده است.");
        }
        if (!nurse.getLicenseNumber().equals(dto.licenseNumber())
                && nurseRepository.existsByLicenseNumber(dto.licenseNumber())) {
            throw new DuplicateResourceException("این شماره نظام پرستاری قبلاً ثبت شده است.");
        }
        Department department = departmentService.getDepartmentById(dto.departmentId());
        nurse.updateProfile(dto.firstName(), dto.lastName(), dto.nationalId(),
                dto.phoneNumber(), dto.licenseNumber(), department, dto.shift());
        if (nurse.getUser() != null) {
            nurse.getUser().linkDepartment(department);
        }
        return nurse;
    }

    /** غیرفعال‌کردن پرستار: حساب کاربری هم غیرفعال می‌شود (دیگر نمی‌تواند وارد شود). */
    @Transactional
    public void deactivateNurse(Long id) {
        Nurse nurse = getNurseById(id);
        nurse.deactivate();
        if (nurse.getUser() != null) {
            nurse.getUser().disable();
        }
    }

    @Transactional
    public void activateNurse(Long id) {
        Nurse nurse = getNurseById(id);
        nurse.activate();
        if (nurse.getUser() != null) {
            nurse.getUser().enable();
        }
    }

}
