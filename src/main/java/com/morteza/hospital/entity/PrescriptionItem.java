package com.morteza.hospital.entity;

import jakarta.persistence.*;

/**
 * یک قلم دارویی در نسخه. پس از نهایی شدن نسخه، قابل ویرایش نیست.
 */
@Entity
@Table(name = "prescription_items")
public class PrescriptionItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prescription_id", nullable = false)
    private Prescription prescription;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "medicine_id", nullable = false, updatable = false)
    private Medicine medicine;

    @Column(nullable = false, length = 100)
    private String dosage;

    @Column(nullable = false, length = 100)
    private String frequency;

    @Column(length = 100)
    private String duration;

    @Column(nullable = false)
    private Integer quantity;

    @Column(length = 500)
    private String instructions;

    /** الزامی برای JPA */
    protected PrescriptionItem() {
    }

    /** نسخه از طریق Prescription.addItem(...) وصل می‌شود. */
    public PrescriptionItem(Medicine medicine, String dosage, String frequency,
                            String duration, Integer quantity, String instructions) {
        if (medicine == null) {
            throw new IllegalArgumentException("medicine must not be null");
        }
        if (!medicine.isActive()) {
            throw new IllegalArgumentException("medicine is not active: " + medicine.getName());
        }
        this.medicine = medicine;
        this.dosage = requireNotBlank(dosage, "dosage");
        this.frequency = requireNotBlank(frequency, "frequency");
        this.duration = duration;
        this.quantity = requirePositive(quantity);
        this.instructions = instructions;
    }

    // ---------- منطق دامنه ----------

    public void updateInstructions(String instructions) {
        requireEditable();
        this.instructions = instructions;
    }

    public void updateDosage(String dosage) {
        requireEditable();
        this.dosage = requireNotBlank(dosage, "dosage");
    }

    public void updateQuantity(Integer quantity) {
        requireEditable();
        this.quantity = requirePositive(quantity);
    }

    // ---------- کمکی ----------

    private void requireEditable() {
        if (prescription != null && prescription.isFinalized()) {
            throw new IllegalStateException("prescription is finalized; item cannot be modified");
        }
    }

    private static String requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    private static Integer requirePositive(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        return quantity;
    }

    /** فقط برای هماهنگی دوطرفه رابطه توسط Prescription (package-private). */
    void setPrescription(Prescription prescription) {
        this.prescription = prescription;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Prescription getPrescription() { return prescription; }
    public Medicine getMedicine() { return medicine; }
    public String getDosage() { return dosage; }
    public String getFrequency() { return frequency; }
    public String getDuration() { return duration; }
    public Integer getQuantity() { return quantity; }
    public String getInstructions() { return instructions; }

    @Override
    public String toString() {
        return "PrescriptionItem{id=" + id + ", medicine=" + medicine.getName() + ", qty=" + quantity + "}";
    }
}