package com.morteza.hospital.entity;

import com.morteza.hospital.enums.NurseShift;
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
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

/**
 * پرستار: پروفایل شغلی متصل به یک حساب کاربری با نقش {@code NURSE}.
 * <p>
 * مدیر سیستم پرستار را از صفحه‌ی کاربران (دکمه‌ی «پرستار جدید») می‌سازد؛ حساب کاربری و
 * این پروفایل در یک تراکنش ساخته می‌شوند. هنگام بستری، پذیرش پرستار مسئول را از میان
 * پرستارانِ فعالِ <b>همان بخشی</b> که تخت در آن است انتخاب می‌کند و پرستار در فهرست
 * بیماران فقط بیمارانِ بستریِ خودش را می‌بیند.
 */
@Entity
@Table(name = "nurses")
public class Nurse {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** حساب کاربری ورود به سیستم (یک‌به‌یک). */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, updatable = false)
    private User user;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    /** کد ملی (یکتا). */
    @Column(name = "national_id", nullable = false, unique = true, length = 10)
    private String nationalId;

    @Column(name = "phone_number", length = 20)
    private String phoneNumber;

    /** شماره نظام پرستاری (یکتا). */
    @Column(name = "license_number", nullable = false, unique = true, length = 30)
    private String licenseNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @Enumerated(EnumType.STRING)
    @Column(name = "shift_type", nullable = false, length = 20)
    private NurseShift shift = NurseShift.MORNING;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version
    private Long version;

    /** الزامی برای JPA */
    protected Nurse() {
    }

    public Nurse(User user, String firstName, String lastName, String nationalId,
                 String phoneNumber, String licenseNumber, Department department, NurseShift shift) {
        if (user == null) {
            throw new IllegalArgumentException("حساب کاربری پرستار الزامی است.");
        }
        if (department == null) {
            throw new IllegalArgumentException("بخش پرستار الزامی است.");
        }
        this.user = user;
        setFirstName(firstName);
        setLastName(lastName);
        setNationalId(nationalId);
        setPhoneNumber(phoneNumber);
        setLicenseNumber(licenseNumber);
        this.department = department;
        this.shift = shift == null ? NurseShift.MORNING : shift;
        this.active = true;
        this.createdAt = LocalDateTime.now();
    }

    // ---------- منطق دامنه ----------

    public void updateProfile(String firstName, String lastName, String nationalId,
                              String phoneNumber, String licenseNumber,
                              Department department, NurseShift shift) {
        setFirstName(firstName);
        setLastName(lastName);
        setNationalId(nationalId);
        setPhoneNumber(phoneNumber);
        setLicenseNumber(licenseNumber);
        if (department == null) {
            throw new IllegalArgumentException("بخش پرستار الزامی است.");
        }
        this.department = department;
        this.shift = shift == null ? NurseShift.MORNING : shift;
    }

    public void activate() {
        this.active = true;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    /** آیا پرستار به این بخش تعلق دارد؟ (مبنای فیلتر انتخاب پرستار هنگام بستری) */
    public boolean belongsToDepartment(Long departmentId) {
        return department != null && department.getId() != null
                && department.getId().equals(departmentId);
    }

    private void setFirstName(String firstName) {
        if (firstName == null || firstName.isBlank()) {
            throw new IllegalArgumentException("نام پرستار الزامی است.");
        }
        this.firstName = firstName.trim();
    }

    private void setLastName(String lastName) {
        if (lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException("نام خانوادگی پرستار الزامی است.");
        }
        this.lastName = lastName.trim();
    }

    private void setNationalId(String nationalId) {
        if (nationalId == null || !nationalId.trim().matches("\\d{10}")) {
            throw new IllegalArgumentException("کد ملی باید ۱۰ رقم باشد.");
        }
        this.nationalId = nationalId.trim();
    }

    private void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = (phoneNumber == null || phoneNumber.isBlank()) ? null : phoneNumber.trim();
    }

    private void setLicenseNumber(String licenseNumber) {
        if (licenseNumber == null || licenseNumber.isBlank()) {
            throw new IllegalArgumentException("شماره نظام پرستاری الزامی است.");
        }
        this.licenseNumber = licenseNumber.trim();
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getNationalId() { return nationalId; }
    public String getPhoneNumber() { return phoneNumber; }
    public String getLicenseNumber() { return licenseNumber; }
    public Department getDepartment() { return department; }
    public NurseShift getShift() { return shift; }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "Nurse{id=" + id + ", name=" + getFullName() + "}";
    }
}
