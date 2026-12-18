package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import com.morteza.hospital.enums.ChargeSource;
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

    /** منشأ قلم: دستی یا خودکار (نوبت/بستری/اقامت/نسخه). */
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ChargeSource source = ChargeSource.MANUAL;

    /** شناسه‌ی مرجعِ قلمِ خودکار (نوبت، بستری، نسخه) برای جلوگیری از تکرار. */
    @Column(name = "reference_id")
    private Long referenceId;

    /** الزامی برای JPA */
    protected InvoiceItem() {
    }

    /** قلم دستی (ورودی حسابدار). */
    public InvoiceItem(String description, Integer quantity, BigDecimal unitPrice) {
        this(description, quantity, unitPrice, ChargeSource.MANUAL, null);
    }

    /** قلم خودکار با منشأ و مرجع مشخص. */
    public InvoiceItem(String description, Integer quantity, BigDecimal unitPrice,
                       ChargeSource source, Long referenceId) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("description must not be blank");
        }
        if (quantity == null || quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        this.description = description.trim();
        this.quantity = quantity;
        this.unitPrice = requireNonNegative(unitPrice);
        this.source = source == null ? ChargeSource.MANUAL : source;
        this.referenceId = referenceId;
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

    /**
     * بازمحاسبه‌ی یک قلمِ <b>خودکار</b> (مثل هزینه‌ی اقامت شبانه).
     * برخلاف {@link #updatePrice(BigDecimal)} که فقط در پیش‌نویس مجاز است، این متد
     * روی صورت‌حسابِ صادرشده هم کار می‌کند چون مبلغش را سیستم تعیین می‌کند، نه کاربر.
     * صورت‌حسابِ بسته/لغوشده همچنان دست‌نخورده می‌ماند.
     */
    public void applySystemCharge(String newDescription, int newQuantity, BigDecimal newUnitPrice) {
        if (source == ChargeSource.MANUAL) {
            throw new IllegalStateException("manual item cannot be recalculated by the system");
        }
        if (newDescription == null || newDescription.isBlank()) {
            throw new IllegalArgumentException("description must not be blank");
        }
        if (newQuantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        if (invoice != null && (invoice.isClosed()
                || invoice.getStatus() == InvoiceStatus.CANCELLED)) {
            throw new IllegalStateException("این صورت‌حساب بسته شده و قابل تغییر نیست.");
        }
        this.description = newDescription.trim();
        this.quantity = newQuantity;
        this.unitPrice = requireNonNegative(newUnitPrice);
        if (invoice != null) {
            invoice.recalculatePaymentStatus();
        }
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
    public ChargeSource getSource() { return source; }
    public Long getReferenceId() { return referenceId; }

    @Override
    public String toString() {
        return "InvoiceItem{id=" + id + ", description=" + description + ", qty=" + quantity + "}";
    }
}