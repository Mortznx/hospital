package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import com.morteza.hospital.enums.Gender;
import com.morteza.hospital.enums.MaritalStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * اطلاعات اختصاصی بیمار؛ فیلدهای عمومی از Person ارث می‌رسد.
 */
@Entity
@Table(name = "patients")
public class Patient extends Person {

    @Column(name = "patient_code", nullable = false, unique = true, length = 20)
    private String patientCode;

    @Column(name = "registration_date", nullable = false, updatable = false)
    private LocalDateTime registrationDate;

    @Column(name = "blood_type", length = 3)
    private String bloodType;

    @Column(name = "emergency_contact", length = 15)
    private String emergencyContact;

    @Column(name = "father_name", length = 50)
    private String fatherName;

    @Enumerated(EnumType.STRING)
    @Column(name = "marital_status")
    private MaritalStatus maritalStatus;

    @Column(name = "birth_place", length = 100)
    private String birthPlace;

    @Column(name = "companion_name", length = 100)
    private String companionName;
    
    @Column(nullable = false)
    private Boolean active = true;

    /** الزامی برای JPA */
    protected Patient() {
    }

    public Patient(String firstName, String lastName, String nationalId,
                   String phoneNumber, LocalDate birthDate,
                   Gender gender, String address,
                   String patientCode, String bloodType, String emergencyContact) {
        super(firstName, lastName, nationalId, phoneNumber, birthDate, gender, address);
        setPatientCode(patientCode);
        setBloodType(bloodType);
        this.emergencyContact = emergencyContact;
        this.registrationDate = LocalDateTime.now();
        this.active = true;
    }

    /** تاریخ ثبت‌نام در صورت نبودن، هنگام ذخیره‌سازی مقداردهی می‌شود. */
    @PrePersist
    private void onCreate() {
        if (registrationDate == null) {
            registrationDate = LocalDateTime.now();
        }
        if (active == null) {
            active = true;
        }
    }

    // ---------- منطق دامنه ----------

    /** به‌روزرسانی اطلاعات اختصاصی بیمار؛ کد بیمار و تاریخ ثبت‌نام تغییر نمی‌کنند. */
    public void updateProfileInfo(String fatherName, MaritalStatus maritalStatus,
                                  String birthPlace, String companionName) {
        this.fatherName = normalize(fatherName);
        this.maritalStatus = maritalStatus;
        this.birthPlace = normalize(birthPlace);
        this.companionName = normalize(companionName);
    }

    public void updatePatientInfo(String bloodType, String emergencyContact, String fatherName , MaritalStatus maritalStatus, String birthday , String compaionName) {
        setBloodType(bloodType);
        this.emergencyContact = emergencyContact;
        this.fatherName = fatherName;
        this.maritalStatus = maritalStatus;
        this.birthPlace = birthday;
        this.companionName = compaionName;
    }

    public void deactivate() {
        this.active = false;
    }

    public void activate() {
        this.active = true;
    }

    public boolean isActive() {
        return Boolean.TRUE.equals(active);
    }

    private static String normalize(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    // ---------- Getter / Setter ----------

    public String getPatientCode() {
        return patientCode;
    }

    private void setPatientCode(String patientCode) {
        if (patientCode == null || patientCode.isBlank()) {
            throw new IllegalArgumentException("patientCode must not be blank");
        }
        this.patientCode = patientCode.trim();
    }

    public LocalDateTime getRegistrationDate() {
        return registrationDate;
    }

    public String getBloodType() {
        return bloodType;
    }

    public void setBloodType(String bloodType) {
        if (bloodType != null && !bloodType.matches("(A|B|AB|O)[+-]")) {
            throw new IllegalArgumentException("bloodType must be one of A, B, AB, O with + or -");
        }
        this.bloodType = bloodType;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public String getFatherName() {
        return fatherName;
    }

    public MaritalStatus getMaritalStatus() {
        return maritalStatus;
    }

    public String getBirthPlace() {
        return birthPlace;
    }

    public String getCompanionName() {
        return companionName;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    // getFullName() از Person ارث می‌رسد.
}