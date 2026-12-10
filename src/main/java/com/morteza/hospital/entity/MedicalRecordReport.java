package com.morteza.hospital.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * «گزارش» بخش/پذیرش روی یک پرونده‌ی پزشکی.
 * گزارش فقط اضافه می‌شود؛ هیچ متدی برای ویرایش یا حذف گزارش عمداً وجود ندارد
 * (بخش چیزی را از پرونده تغییر نمی‌دهد، فقط گزارش اضافه می‌کند).
 */
@Entity
@Table(name = "medical_record_reports")
public class MedicalRecordReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_record_id", nullable = false, updatable = false)
    private MedicalRecord medicalRecord;

    /** کاربری که گزارش را ثبت کرده است. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false, updatable = false)
    private User author;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /** علائم بیمار؛ بخش اصلی گزارش. */
    @Column(columnDefinition = "TEXT", nullable = false, updatable = false)
    private String symptoms;

    /** توضیحات/شرح تکمیلی گزارش (اختیاری). */
    @Column(columnDefinition = "TEXT", updatable = false)
    private String notes;

    /** الزامی برای JPA */
    protected MedicalRecordReport() {
    }

    public MedicalRecordReport(MedicalRecord medicalRecord, User author, String symptoms, String notes) {
        if (medicalRecord == null || author == null) {
            throw new IllegalArgumentException("medicalRecord and author must not be null");
        }
        if (symptoms == null || symptoms.isBlank()) {
            throw new IllegalArgumentException("symptoms must not be blank");
        }
        this.medicalRecord = medicalRecord;
        this.author = author;
        this.symptoms = symptoms;
        this.notes = notes;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public User getAuthor() { return author; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public String getSymptoms() { return symptoms; }
    public String getNotes() { return notes; }

    @Override
    public String toString() {
        return "MedicalRecordReport{id=" + id + ", createdAt=" + createdAt + "}";
    }
}