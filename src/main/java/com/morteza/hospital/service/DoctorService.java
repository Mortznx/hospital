package com.morteza.hospital.service;

import com.morteza.hospital.dto.DoctorDTO;
import com.morteza.hospital.entity.Department;
import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.DepartmentRepository;
import com.morteza.hospital.repository.DoctorRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DoctorService {

    private final DoctorRepository doctorRepository;
    private final DepartmentRepository departmentRepository;
    private final UserService userService;

    public DoctorService(DoctorRepository doctorRepository,
                         DepartmentRepository departmentRepository,
                         UserService userService) {
        this.doctorRepository = doctorRepository;
        this.departmentRepository = departmentRepository;
        this.userService = userService;
    }

    // ---------- ثبت و ویرایش ----------

    @Transactional
    public Doctor registerDoctor(DoctorDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        Department department = findActiveDepartment(dto.departmentId());

        // سازنده اعتبارسنجی و trim را انجام می‌دهد
        Doctor doctor = new Doctor(
                dto.firstName(), dto.lastName(), dto.nationalId(),
                dto.phoneNumber(), dto.birthDate(), dto.gender(), dto.address(),
                dto.medicalCode(), dto.specialization(), dto.visitFee(), department);

        if (doctorRepository.existsByMedicalCode(doctor.getMedicalCode())) {
            throw new DuplicateResourceException("a doctor with this medical code already exists");
        }
        if (doctorRepository.existsByNationalId(doctor.getNationalId())) {
            throw new DuplicateResourceException("a doctor with this national id already exists");
        }
        // --- این بلوکِ قدیمی را حذف کنید: ---
        // try {
        //     return doctorRepository.save(doctor);
        // } catch (DataIntegrityViolationException e) {
        //     throw new DuplicateResourceException("national id or medical code already exists");
        // }
        // --- و با این جایگزین کنید: ---
        Doctor saved;
        try {
            saved = doctorRepository.save(doctor);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("national id or medical code already exists");
        }
        // حساب پزشک در پس‌زمینه و در همین ترنزاکشن ساخته می‌شود:
        // یوزرنیم = شماره نظام پزشکی، رمز = کد ملی؛ اگر شکست بخورد کل ثبت پزشک rollback می‌شود.
        userService.createDoctorAccount(saved);
        return saved;
    }

    /** شماره نظام پزشکی و کد ملی تغییر نمی‌کنند. */
    @Transactional
    public Doctor updateDoctor(Long id, DoctorDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        Doctor existing = getDoctorById(id);
        Department target = resolveTargetDepartment(existing, dto.departmentId());

        existing.updatePersonalInfo(
                dto.firstName(), dto.lastName(),
                dto.phoneNumber(), dto.birthDate(),
                dto.gender(), dto.address());
        existing.updateDoctorInfo(dto.specialization(), dto.visitFee(), target);
        return existing; // dirty checking
    }

    @Transactional
    public void updateVisitFee(Long doctorId, BigDecimal fee) {
        getDoctorById(doctorId).changeVisitFee(fee);
    }

    // ---------- جست‌وجو ----------

    public Doctor getDoctorById(Long id) {
        return doctorRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", id));
    }

    public Page<Doctor> getAllDoctors(Pageable pageable) {
        return doctorRepository.findAll(pageable);
    }

    /** همان فیلتر بخش، با صفحه‌بندی (برای حساب پذیرش متصل به بخش). */
    public Page<Doctor> getDoctorsByDepartmentPaged(Long departmentId, Pageable pageable) {
        if (!departmentRepository.existsById(Ids.require(departmentId, "departmentId"))) {
            throw new ResourceNotFoundException("Department", departmentId);
        }
        return doctorRepository.findByDepartmentId(departmentId, pageable);
    }

    public List<Doctor> getDoctorsByDepartment(Long departmentId) {
        if (!departmentRepository.existsById(Ids.require(departmentId, "departmentId"))) {
            throw new ResourceNotFoundException("Department", departmentId);
        }
        return doctorRepository.findByDepartmentId(departmentId);
    }

    // DoctorService: برای فهرست پزشکان در فرم نوبت
    public List<Doctor> getActiveDoctors() {
        return doctorRepository.findByActiveTrue();
    }

    // ---------- فعال/غیرفعال ----------

    @Transactional
    public void deactivateDoctor(Long id) {
        getDoctorById(id).deactivate();
    }

    @Transactional
    public void activateDoctor(Long id) {
        getDoctorById(id).activate();
    }

    // ---------- کمکی ----------

    private Department findActiveDepartment(Long departmentId) {
        Department managed = departmentRepository.findById(Ids.require(departmentId, "departmentId"))
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
        if (!managed.isActive()) {
            throw new IllegalStateException("department is not active");
        }
        return managed;
    }

    /** اگر بخش عوض نشده، بخش فعلی (حتی غیرفعال) پذیرفته می‌شود؛ بخش جدید باید فعال باشد. */
    private Department resolveTargetDepartment(Doctor existing, Long requestedId) {
        Ids.require(requestedId, "departmentId");
        if (requestedId.equals(existing.getDepartment().getId())) {
            return existing.getDepartment();
        }
        return findActiveDepartment(requestedId);
    }
} 