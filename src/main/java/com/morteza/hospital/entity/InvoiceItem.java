package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import com.morteza.hospital.enums.InvoiceStatus;

/**
 * یک هزینه در صورت‌حساب (ویزیت، بستری، خدمات پزشکی و...).
 * قیمت فقط تا زمانی که صورت‌حساب DRAFT است قابل تغییر است.
 */
@Entity
@Table(name = "invoice_items")
public class InvoiceItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false)
    private Invoice invoice;

    @Column(nullable = false, length = 200)
    private String description;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;

    /** الزامی برای JPA */
    protected InvoiceItem() {
    }

    /** صورت‌حساب از طریق Invoice.addItem(...) وصل می‌شود. */
    public InvoiceItem(String description, Integer quantity, BigDecimal unitPrice) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("description must not be blank");
        }
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = requireNonNegative(unitPrice);
    }

    // ---------- منطق دامنه ----------

    /** تعداد × قیمت واحد */
    public BigDecimal calculateTotalPrice() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public void updatePrice(BigDecimal newPrice) {
        if (invoice != null && invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw new IllegalStateException("invoice is not a draft; price cannot be changed");
        }
        this.unitPrice = requireNonNegative(newPrice);
    }

    public BigDecimal getTotalPrice() {
        return calculateTotalPrice();
    }

    private static BigDecimal requireNonNegative(BigDecimal price) {
        if (price == null || price.signum() < 0) {
            throw new IllegalArgumentException("price must not be null or negative");
        }
        return price;
    }

    /** فقط برای هماهنگی دوطرفه رابطه توسط Invoice (package-private). */
    void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public String getDescription() { return description; }
    public Integer getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }

    @Override
    public String toString() {
        return "InvoiceItem{id=" + id + ", description=" + description + ", qty=" + quantity + "}";
    }
}