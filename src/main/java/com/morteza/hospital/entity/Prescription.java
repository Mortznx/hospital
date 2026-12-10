package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * نسخه پزشکی. تا قبل از نهایی شدن قابل ویرایش است.
 */
@Entity
@Table(name = "prescriptions")
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medical_record_id", nullable = false, updatable = false)
    private MedicalRecord medicalRecord;

    @Column(name = "prescription_date", nullable = false, updatable = false)
    private LocalDateTime prescriptionDate;

    @Column(length = 1000)
    private String notes;

    @Column(nullable = false)
    private boolean finalized = false;

    /** چاپ نسخه = تحویل دارو؛ فقط یک بار از موجودی کم می‌شود. */
    @Column(nullable = false)
    private boolean printed = false;

    @Column(name = "printed_at")
    private LocalDateTime printedAt;

    @Column(name = "printed_by", length = 100)
    private String printedBy;

    @OneToMany(mappedBy = "prescription", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PrescriptionItem> items = new ArrayList<>();

    /** الزامی برای JPA */
    protected Prescription() {
    }

    public Prescription(MedicalRecord medicalRecord, String notes) {
        if (medicalRecord == null) {
            throw new IllegalArgumentException("medicalRecord must not be null");
        }
        this.medicalRecord = medicalRecord;
        this.notes = notes;
        this.prescriptionDate = LocalDateTime.now();
    }

    // ---------- منطق دامنه ----------

    public void addItem(PrescriptionItem item) {
        requireEditable();
        if (item == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        items.add(item);
        item.setPrescription(this);
    }

    public void removeItem(PrescriptionItem item) {
        requireEditable();
        if (items.remove(item)) {
            item.setPrescription(null);
        }
    }

    public void updateNotes(String notes) {
        requireEditable();
        this.notes = notes;
    }

    /** پس از نهایی شدن، اقلام و توضیحات دیگر تغییر نمی‌کنند. */
    public void finalizePrescription() {
        requireEditable();
        if (items.isEmpty()) {
            throw new IllegalStateException("cannot finalize a prescription without items");
        }
        this.finalized = true;
    }

    /** چاپ برای داروخانه؛ اگر قبلاً چاپ شده باشد هیچ اتفاقی نمی‌افتد (idempotent). */
    public void markPrinted(String username) {
        if (this.printed) {
            throw new IllegalStateException("این نسخه قبلاً چاپ شده است.");
        }
        this.printed = true;
        this.printedAt = LocalDateTime.now();
        this.printedBy = username;
    }

    private void requireEditable() {
        if (finalized) {
            throw new IllegalStateException("prescription is finalized and cannot be modified");
        }
    }

    // ---------- Getter ----------

    public List<PrescriptionItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public Long getId() { return id; }
    public MedicalRecord getMedicalRecord() { return medicalRecord; }
    public LocalDateTime getPrescriptionDate() { return prescriptionDate; }
    public String getNotes() { return notes; }
    public boolean isFinalized() { return finalized; }
    public boolean isPrinted() { return printed; }
    public LocalDateTime getPrintedAt() { return printedAt; }
    public String getPrintedBy() { return printedBy; }

    @Override
    public String toString() {
        return "Prescription{id=" + id + ", date=" + prescriptionDate + ", finalized=" + finalized + "}";
    }
}