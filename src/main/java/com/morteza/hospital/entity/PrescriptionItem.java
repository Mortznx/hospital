package com.morteza.hospital.entity;

import jakarta.persistence.*;

/**
 * یک قلم دارویی در نسخه. پس از نهایی شدن نسخه، قابل ویرایش نیست.
 * توضیحات هر دارو (instructions) برای هر قلم اجباری است.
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

    /** تعداد واحد داروی موردنیاز (مثلاً ۱۰ عدد قرص). */
    @Column(nullable = false)
    private Integer quantity;

    /** توضیحات مختص همین قلم دارو (اجباری). */
    @Column(length = 500, nullable = false)
    private String instructions;

    /** الزامی برای JPA */
    protected PrescriptionItem() {
    }

    /** نسخه از طریق Prescription.addItem(...) وصل می‌شود. */
    public PrescriptionItem(Medicine medicine, Integer quantity, String instructions) {
        if (medicine == null) {
            throw new IllegalArgumentException("medicine must not be null");
        }
        if (!medicine.isActive()) {
            throw new IllegalArgumentException("medicine is not active: " + medicine.getName());
        }
        this.medicine = medicine;
        this.quantity = requirePositive(quantity);
        this.instructions = requireNotBlank(instructions, "instructions");
    }

    private static Integer requirePositive(Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        return quantity;
    }

    private static String requireNotBlank(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value.trim();
    }

    /** فقط برای هماهنگی دوطرفه رابطه توسط Prescription (package-private). */
    void setPrescription(Prescription prescription) {
        this.prescription = prescription;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Prescription getPrescription() { return prescription; }
    public Medicine getMedicine() { return medicine; }
    public Integer getQuantity() { return quantity; }
    public String getInstructions() { return instructions; }
}
