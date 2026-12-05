package com.morteza.hospital.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.morteza.hospital.enums.Gender;

/**
 * اطلاعات پزشکان بیمارستان؛ فیلدهای عمومی از Person ارث می‌رسد.
 */
@Entity
@Table(name = "doctors")
public class Doctor extends Person {

    @Column(name = "medical_code", nullable = false, unique = true, length = 20)
    private String medicalCode;

    @Column(nullable = false, length = 100)
    private String specialization;

    @Column(name = "visit_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal visitFee;

    @Column(nullable = false)
    private Boolean active = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "department_id", nullable = false)
    private Department department;

    @OneToMany(mappedBy = "doctor")
    private List<Appointment> appointments = new ArrayList<>();

    @OneToMany(mappedBy = "doctor")
    private List<MedicalRecord> medicalRecords = new ArrayList<>();

    @OneToMany(mappedBy = "doctor", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DoctorSchedule> doctorSchedules = new ArrayList<>();

    /** الزامی برای JPA */
    protected Doctor() {
    }

    public Doctor(String firstName, String lastName, String nationalId,
                  String phoneNumber, LocalDate birthDate,
                  Gender gender, String address,
                  String medicalCode, String specialization,
                  BigDecimal visitFee, Department department) {
        super(firstName, lastName, nationalId, phoneNumber, birthDate, gender, address);
        setMedicalCode(medicalCode);
        setSpecialization(specialization);
        setVisitFee(visitFee);
        setDepartment(department);
        this.active = true;
    }

    // ---------- منطق دامنه ----------

    /** به‌روزرسانی اطلاعات اختصاصی پزشک؛ شماره نظام پزشکی تغییر نمی‌کند. */
    public void updateDoctorInfo(String specialization, BigDecimal visitFee, Department department) {
        setSpecialization(specialization);
        setVisitFee(visitFee);
        setDepartment(department);
    }

    public void changeVisitFee(BigDecimal newFee) {
        setVisitFee(newFee);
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

    // ---------- مدیریت روابط ----------

    public void addWorkSchedule(DoctorSchedule schedule) {
        if (schedule == null) {
            throw new IllegalArgumentException("schedule must not be null");
        }
        doctorSchedules.add(schedule);
        schedule.setDoctor(this);
    }

    public void removeWorkSchedule(DoctorSchedule schedule) {
        if (schedule == null) {
            throw new IllegalArgumentException("schedule must not be null");
        }
        if (doctorSchedules.remove(schedule)) {
            schedule.setDoctor(null);
        }
    }

    // ---------- Getter / Setter ----------

    public String getMedicalCode() {
        return medicalCode;
    }

    private void setMedicalCode(String medicalCode) {
        if (medicalCode == null || medicalCode.isBlank()) {
            throw new IllegalArgumentException("medicalCode must not be blank");
        }
        this.medicalCode = medicalCode.trim();
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        if (specialization == null || specialization.isBlank()) {
            throw new IllegalArgumentException("specialization must not be blank");
        }
        this.specialization = specialization.trim();
    }

    public BigDecimal getVisitFee() {
        return visitFee;
    }

    private void setVisitFee(BigDecimal visitFee) {
        if (visitFee == null || visitFee.signum() < 0) {
            throw new IllegalArgumentException("visitFee must not be null or negative");
        }
        this.visitFee = visitFee;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        if (department == null) {
            throw new IllegalArgumentException("department must not be null");
        }
        this.department = department;
    }

    // نمایش فقط‌خواندنی لیست‌ها (جلوگیری از تغییر مستقیم از بیرون)
    public List<Appointment> getAppointments() {
        return Collections.unmodifiableList(appointments);
    }

    public List<MedicalRecord> getMedicalRecords() {
        return Collections.unmodifiableList(medicalRecords);
    }

    public List<DoctorSchedule> getWorkSchedules() {
        return Collections.unmodifiableList(doctorSchedules);
    }

    public List<DoctorSchedule> getDoctorSchedules() {
        return Collections.unmodifiableList(doctorSchedules);
    }

    // getFullName() از Person ارث می‌رسد.
}