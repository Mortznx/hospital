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
 * «گزارش بخش» — همان نقش «پرونده‌ی پزشک» را برای مسئول بخش دارد:
 * مسئول بخش (پذیرش) هر زمان خواست، بدون نیاز به نوبت/پرونده، گزارشی برای بیمار ثبت می‌کند.
 * برخلاف پرونده پزشکی فقط «علائم» و «توضیحات» دارد؛ هیچ متدی برای ویرایش/حذف ندارد (ثبت یک‌باره).
 */
@Entity
@Table(name = "ward_reports")
public class WardReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private Patient patient;

    /** کاربری که گزارش را ثبت کرده است. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false, updatable = false)
    private User author;

    @Column(name = "report_date", nullable = false, updatable = false)
    private LocalDateTime reportDate;

    /** علائم بیمار (اجباری). */
    @Column(columnDefinition = "TEXT", nullable = false, updatable = false)
    private String symptoms;

    /** توضیحات تکمیلی (اختیاری). */
    @Column(columnDefinition = "TEXT", updatable = false)
    private String notes;

    /** الزامی برای JPA */
    protected WardReport() {
    }

    public WardReport(Patient patient, User author, String symptoms, String notes) {
        if (patient == null || author == null) {
            throw new IllegalArgumentException("patient and author must not be null");
        }
        if (symptoms == null || symptoms.isBlank()) {
            throw new IllegalArgumentException("symptoms must not be blank");
        }
        this.patient = patient;
        this.author = author;
        this.symptoms = symptoms;
        this.notes = notes;
        this.reportDate = LocalDateTime.now();
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public User getAuthor() { return author; }
    public LocalDateTime getReportDate() { return reportDate; }
    public String getSymptoms() { return symptoms; }
    public String getNotes() { return notes; }

    @Override
    public String toString() {
        return "WardReport{id=" + id + ", reportDate=" + reportDate + "}";
    }
}
