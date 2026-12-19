package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.Objects;

import com.morteza.hospital.enums.UserRole;

/**
 * حساب کاربری سیستم (ورود به نرم‌افزار).
 * با Patient و Doctor متفاوت است: آن‌ها موجودیت‌های بیمارستان‌اند،
 * این کلاس فقط اطلاعات احراز هویت و سطح دسترسی را نگه می‌دارد.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /** هش BCrypt؛ هرگز رمز خام ذخیره نمی‌شود. */
    @Column(name = "password_hash", nullable = false, length = 60)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** فقط برای حساب‌هایی با نقش RECEPTIONIST: بخشی که این حساب مسئول آن است؛ null یعنی بدون محدودیت. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "department_id")
    private Department department;

    /** فقط برای کاربرانی با نقش DOCTOR مقدار دارد. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doctor_id", unique = true)
    private Doctor doctorProfile;

    /**
     * پروفایل پرستار؛ فقط برای کاربرانی که نقششان {@code NURSE} است پر می‌شود.
     * (مدیریت از سمت {@code Nurse} انجام می‌شود؛ این‌جا فقط برای نمایش/ناوبری است.)
     */
    @OneToOne(mappedBy = "user", fetch = FetchType.LAZY)
    private Nurse nurseProfile;

    /** الزامی برای JPA */
    protected User() {
    }

    public User(String username, String passwordHash, UserRole role) {
        setUsername(username);
        setPasswordHash(passwordHash);
        setRole(role);
        this.enabled = true;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    private void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (enabled == null) {
            enabled = true;
        }
    }

    // ---------- منطق دامنه ----------

    /** ورودی باید از قبل با BCrypt هش شده باشد. */
    public void changePassword(String newPasswordHash) {
        setPasswordHash(newPasswordHash);
    }

    public void enable() {
        this.enabled = true;
    }

    public void disable() {
        this.enabled = false;
    }

    public boolean isEnabled() {
        return Boolean.TRUE.equals(enabled);
    }

    /** اتصال پروفایل پزشک؛ فقط برای نقش DOCTOR مجاز است. */
    public void linkDoctorProfile(Doctor doctor) {
        if (doctor == null) {
            throw new IllegalArgumentException("doctor must not be null");
        }
        if (role != UserRole.DOCTOR) {
            throw new IllegalStateException("only users with role DOCTOR can have a doctor profile");
        }
        this.doctorProfile = doctor;
    }

    /** اتصال پروفایل پرستار؛ فقط برای نقش NURSE مجاز است. */
    public void linkNurseProfile(Nurse nurse) {
        if (nurse == null) {
            throw new IllegalArgumentException("nurse must not be null");
        }
        if (role != UserRole.NURSE) {
            throw new IllegalStateException("only users with role NURSE can have a nurse profile");
        }
        this.nurseProfile = nurse;
    }

    // ---------- Getter / Setter ----------

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    private void setUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("username must not be blank");
        }
        this.username = username.trim();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    private void setPasswordHash(String passwordHash) {
        // هش BCrypt همیشه 60 کاراکتر است و با $2a$ ، $2b$ یا $2y$ شروع می‌شود
        if (passwordHash == null || !passwordHash.matches("^\\$2[aby]\\$\\d{2}\\$.{53}$")) {
            throw new IllegalArgumentException("passwordHash must be a valid BCrypt hash");
        }
        this.passwordHash = passwordHash;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        if (role == null) {
            throw new IllegalArgumentException("role must not be null");
        }
        if (role != UserRole.DOCTOR) {
            this.doctorProfile = null; // پروفایل پزشک فقط برای نقش DOCTOR معنی دارد
        }
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** اتصال/جدا کردن حساب از بخش (فقط برای پذیرش استفاده می‌شود؛ اعتبارسنجی نقش در سرویس است). */
    public void linkDepartment(Department department) {
        this.department = department;
    }

    public void clearDepartment() {
        this.department = null;
    }

    public Department getDepartment() {
        return department;
    }

    public Nurse getNurseProfile() {
        return nurseProfile;
    }

    public Doctor getDoctorProfile() {
        return doctorProfile;
    }

    // ---------- equals / hashCode / toString ----------

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        // نام کاربری کلید طبیعی (Business Key) است
        return Objects.equals(username, other.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username);
    }

    /** عمداً passwordHash در خروجی نیست. */
    @Override
    public String toString() {
        return "User{id=" + id + ", username=" + username + ", role=" + role + "}";
    }
}