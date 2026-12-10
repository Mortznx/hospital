package com.morteza.hospital.service;

import com.morteza.hospital.entity.Doctor;
import com.morteza.hospital.entity.Department;
import com.morteza.hospital.entity.User;
import com.morteza.hospital.enums.UserRole;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.InvalidPasswordException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.DoctorRepository;
import com.morteza.hospital.repository.DepartmentRepository;
import com.morteza.hospital.repository.UserRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final int MIN_PASSWORD_LENGTH = 8;
    private static final int MAX_PASSWORD_BYTES = 72;   // BCrypt limit

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                           DepartmentRepository departmentRepository, DoctorRepository doctorRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User createDoctorAccount(Doctor doctor) {
        if (doctor == null || doctor.getId() == null) {
            throw new IllegalArgumentException("doctor must be persisted before creating its account");
        }
        String username = doctor.getMedicalCode().trim();
        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException(
                    "نام کاربری «" + username + "» (شماره نظام پزشکی این پزشک) قبلاً ثبت شده است.");
        }
        User user = new User(username, passwordEncoder.encode(doctor.getNationalId()), UserRole.DOCTOR);
        user.linkDoctorProfile(doctor);
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("این پزشک قبلاً حساب کاربری دارد.");
        }
    }

    // ---------- create ----------

    @Transactional
    public User createUser(String username, String rawPassword, UserRole role) {
        return createUser(username, rawPassword, role, null);
    }

    /** A DOCTOR user must be linked to a doctor in the same step (DB check: role DOCTOR iff doctor_id). */
    @Transactional
    public User createUser(String username, String rawPassword, UserRole role, Long doctorId) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("نام کاربری نمی‌تواند خالی باشد.");
        }
        if (role == null) {
            throw new IllegalArgumentException("نقش را انتخاب کنید.");
        }
        validateRawPassword(rawPassword);

        String name = username.trim();
        if (userRepository.existsByUsername(name)) {
            throw new DuplicateResourceException("این نام کاربری قبلاً ثبت شده است.");
        }
        User user = new User(name, passwordEncoder.encode(rawPassword), role);
        if (role == UserRole.DOCTOR) {
            user.linkDoctorProfile(findActiveDoctor(doctorId));
        } else if (doctorId != null) {
            throw new IllegalArgumentException("فقط کاربر با نقش پزشک می‌تواند به پزشک وصل شود.");
        }
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("این نام کاربری یا این پزشک قبلاً حساب کاربری دارد.");
        }
    }

    /** مثل حالت ۴ آرگومانی؛ بخش برای پذیرش اختیاری است (null = سراسری / همه‌ی بیمارستان). */
    @Transactional
    public User createUser(String username, String rawPassword, UserRole role, Long doctorId, Long departmentId) {
        if (role == UserRole.RECEPTIONIST) {
            if (departmentId == null) {
                // حساب سراسری: بدون فیلتر بخش
                return createUser(username, rawPassword, role, doctorId);
            }
            User user = createUser(username, rawPassword, role, doctorId);
            user.linkDepartment(findDepartment(departmentId));
            return userRepository.saveAndFlush(user);
        }
        if (departmentId != null) {
            throw new IllegalArgumentException("فقط حساب پذیرش می‌تواند به بخش وصل شود.");
        }
        return createUser(username, rawPassword, role, doctorId);
    }

    /** اتصال/جدا کردن حساب پذیرش از بخش (فقط RECEPTIONIST؛ null یعنی جدا کردن). */
    @Transactional
    public User assignDepartment(Long userId, Long departmentId) {
        User user = getUserById(userId);
        if (user.getRole() != UserRole.RECEPTIONIST) {
            throw new IllegalArgumentException("فقط حساب پذیرش قابل اتصال به بخش است.");
        }
        if (departmentId == null) {
            user.clearDepartment();
        } else {
            user.linkDepartment(findDepartment(departmentId));
        }
        return userRepository.saveAndFlush(user);
    }

    // ---------- read ----------

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    public User getUserById(Long id) {
        return userRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User", username));
    }

    public boolean existsByRole(UserRole role) {
        return userRepository.existsByRole(role);
    }

    /** Active doctors that do not have an account yet (for the user forms). */
    public List<Doctor> getDoctorsWithoutAccount() {
        return doctorRepository.findActiveWithoutAccount();
    }

    // ---------- passwords ----------

    @Transactional
    public void changePassword(Long userId, String oldPassword, String newPassword) {
        User user = getUserById(userId);
        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPasswordHash())) {
            throw new InvalidPasswordException("رمز عبور فعلی اشتباه است.");
        }
        validateRawPassword(newPassword);
        if (oldPassword.equals(newPassword)) {
            throw new IllegalArgumentException("رمز جدید باید با رمز فعلی متفاوت باشد.");
        }
        user.changePassword(passwordEncoder.encode(newPassword));
    }

    /** Admin reset (user forgot the password). */
    @Transactional
    public void resetPassword(Long userId, String newRawPassword) {
        validateRawPassword(newRawPassword);
        getUserById(userId).changePassword(passwordEncoder.encode(newRawPassword));
    }

    // ---------- role and status ----------

    @Transactional
    public User changeUserRole(Long userId, UserRole role, Long doctorId) {
        if (role == null) {
            throw new IllegalArgumentException("نقش را انتخاب کنید.");
        }
        User user = getUserById(userId);
        if (user.getRole() == UserRole.ADMIN && role != UserRole.ADMIN) {
            requireAnotherAdmin(user);
        }
        user.setRole(role);                       // clears the doctor profile unless DOCTOR
        if (role != UserRole.RECEPTIONIST) {
            user.clearDepartment();               // بخش فقط برای پذیرش معنی دارد
        }
        if (role == UserRole.DOCTOR) {
            user.linkDoctorProfile(findActiveDoctor(doctorId));
        }
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("این پزشک قبلاً حساب کاربری دارد.");
        }
    }

    @Transactional
    public void disableUser(Long userId) {
        User user = getUserById(userId);
        if (user.getRole() == UserRole.ADMIN) {
            requireAnotherAdmin(user);
        }
        user.disable();
    }

    @Transactional
    public void enableUser(Long userId) {
        getUserById(userId).enable();
    }

    // ---------- helpers ----------

    private Department findDepartment(Long departmentId) {
        if (departmentId == null) {
            throw new IllegalArgumentException("departmentId must not be null");
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
    }

    /** The system must always keep at least one enabled admin. */
    private void requireAnotherAdmin(User admin) {
        if (admin.isEnabled() && userRepository.countByRoleAndEnabledTrue(UserRole.ADMIN) <= 1) {
            throw new IllegalStateException("حداقل یک مدیر فعال باید در سیستم بماند.");
        }
    }

    private Doctor findActiveDoctor(Long doctorId) {
        if (doctorId == null) {
            throw new IllegalArgumentException("برای نقش پزشک، انتخاب پزشک الزامی است.");
        }
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor", doctorId));
        if (!doctor.isActive()) {
            throw new IllegalStateException("پزشک انتخاب‌شده غیرفعال است.");
        }
        return doctor;
    }

    private void validateRawPassword(String rawPassword) {
        if (rawPassword == null || rawPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("رمز عبور باید حداقل " + MIN_PASSWORD_LENGTH + " کاراکتر باشد.");
        }
        if (rawPassword.getBytes(StandardCharsets.UTF_8).length > MAX_PASSWORD_BYTES) {
            throw new IllegalArgumentException("رمز عبور بیش از حد طولانی است.");
        }
    }
}