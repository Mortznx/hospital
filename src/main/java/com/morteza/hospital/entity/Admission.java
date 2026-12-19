package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.LocalDateTime;
import com.morteza.hospital.enums.AdmissionStatus;
/**
 * سابقه بستری بیمار. اشغال و آزادسازی تخت با چرخه‌ی عمر بستری هماهنگ است.
 */
@Entity
@Table(name = "admissions")
public class Admission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private Patient patient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bed_id", nullable = false)
    private Bed bed;

    /**
     * پرستار مسئول این بستری؛ پذیرش هنگام بستری از میان پرستارانِ فعالِ بخشِ همین تخت
     * انتخاب می‌کند. ممکن است خالی باشد (بستری‌های قدیمی یا بدون انتخاب پرستار).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nurse_id")
    private Nurse nurse;

    @Column(name = "admission_date", nullable = false, updatable = false)
    private LocalDateTime admissionDate;

    @Column(name = "discharge_date")
    private LocalDateTime dischargeDate;

    @Column(name = "admission_reason", nullable = false, length = 500)
    private String admissionReason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AdmissionStatus status;

    /** الزامی برای JPA */
    protected Admission() {
    }

    public Admission(Patient patient, Bed bed, String admissionReason) {
        if (patient == null || bed == null) {
            throw new IllegalArgumentException("patient and bed must not be null");
        }
        if (!patient.isActive()) {
            throw new IllegalArgumentException("patient is not active");
        }
        if (admissionReason == null || admissionReason.isBlank()) {
            throw new IllegalArgumentException("admissionReason must not be blank");
        }
        bed.occupy(); // اگر تخت آزاد نباشد، همین‌جا خطا می‌دهد
        this.patient = patient;
        this.bed = bed;
        this.admissionReason = admissionReason.trim();
        this.admissionDate = LocalDateTime.now();
        this.status = AdmissionStatus.ADMITTED;
    }

    // ---------- منطق دامنه ----------

    public void discharge(LocalDateTime dischargeDate) {
        requireAdmitted();
        if (dischargeDate == null || dischargeDate.isBefore(admissionDate)) {
            throw new IllegalArgumentException("dischargeDate must not be before admissionDate");
        }
        bed.release();
        this.dischargeDate = dischargeDate;
        this.status = AdmissionStatus.DISCHARGED;
    }

    public void changeBed(Bed newBed) {
        requireAdmitted();
        if (newBed == null) {
            throw new IllegalArgumentException("newBed must not be null");
        }
        if (newBed.equals(bed)) {
            throw new IllegalArgumentException("patient is already in this bed");
        }
        newBed.occupy();   // اول تخت جدید؛ اگر خطا داد، تخت قبلی دست‌نخورده می‌ماند
        bed.release();
        this.bed = newBed;
    }

    /** تعیین/تغییر پرستار مسئول؛ فقط برای بستریِ فعال معنا دارد. */
    public void assignNurse(Nurse nurse) {
        requireAdmitted();
        if (nurse == null) {
            throw new IllegalArgumentException("nurse must not be null");
        }
        if (!nurse.isActive()) {
            throw new IllegalArgumentException("nurse is not active");
        }
        this.nurse = nurse;
    }

    public void clearNurse() {
        this.nurse = null;
    }

    public boolean hasNurse() {
        return nurse != null;
    }

    /** مدت بستری؛ برای بستری جاری تا همین لحظه محاسبه می‌شود. */
    public Duration getStayDuration() {
        LocalDateTime end = (dischargeDate != null) ? dischargeDate : LocalDateTime.now();
        return Duration.between(admissionDate, end);
    }

    private void requireAdmitted() {
        if (status != AdmissionStatus.ADMITTED) {
            throw new IllegalStateException("admission is already " + status);
        }
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Patient getPatient() { return patient; }
    public Bed getBed() { return bed; }
    public Nurse getNurse() { return nurse; }
    public LocalDateTime getAdmissionDate() { return admissionDate; }
    public LocalDateTime getDischargeDate() { return dischargeDate; }
    public String getAdmissionReason() { return admissionReason; }
    public AdmissionStatus getStatus() { return status; }

    @Override
    public String toString() {
        return "Admission{id=" + id + ", status=" + status + ", admissionDate=" + admissionDate + "}";
    }
}