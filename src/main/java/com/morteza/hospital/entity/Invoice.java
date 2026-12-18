package com.morteza.hospital.entity;

import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.exception.InsufficientPaymentException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * صورت‌حساب بیمار. مبلغ کل/پرداخت‌شده/باقی‌مانده ذخیره نمی‌شوند،
 * از اقلام و پرداخت‌ها محاسبه می‌شوند.
 * <p>
 * هر بیمار در هر «مراجعه» یک صورت‌حساب باز دارد: تا وقتی صورت‌حساب تسویه/لغو نشده،
 * اقلام بعدی به همان ردیف اضافه می‌شوند. بعد از تسویه (PAID) و ترخیص، مراجعه‌ی
 * بعدی صورت‌حساب تازه می‌سازد و تاریخچه‌ی قبلی دست‌نخورده می‌ماند.
 * «یک باز در هر لحظه» را InvoiceService با قفل ردیف بیمار تضمین می‌کند.
 */
@Entity
@Table(name = "invoices",
       indexes = @Index(name = "idx_invoices_patient", columnList = "patient_id"))
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false, updatable = false)
    private Patient patient;

    @Column(name = "issue_date", nullable = false, updatable = false)
    private LocalDateTime issueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvoiceStatus status;

    /**
     * زمان «بسته‌شدن» صورت‌حساب؛ با ترخیصِ بیمار پر می‌شود.
     * صورت‌حساب بسته دیگر قابل تغییر نیست (نه قلم جدید، نه ترخیص دوباره) و فقط برای
     * مشاهده/چاپ می‌ماند. برای مراجعه‌ی بعدی، صورت‌حساب تازه ساخته می‌شود.
     */
    @Column(name = "closed_at")
    private LocalDateTime closedAt;

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InvoiceItem> items = new ArrayList<>();

    // بدون orphanRemoval: پرداخت یک سند مالی است و حذف نمی‌شود
    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL)
    private List<Payment> payments = new ArrayList<>();

    /** الزامی برای JPA */
    protected Invoice() {
    }

    public Invoice(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("patient must not be null");
        }
        this.patient = patient;
        this.issueDate = LocalDateTime.now();
        this.status = InvoiceStatus.DRAFT;
    }

    // ---------- مدیریت اقلام ----------

    /**
     * افزودن قلم به همین صورت‌حساب (تنها صورت‌حسابِ این مراجعه).
     * صورت‌حساب لغوشده و صورت‌حسابِ بسته‌شده (بعد از ترخیص) قابل تغییر نیستند؛ اگر
     * صورت‌حساب صادر شده باشد مبلغ کل با قلم جدید بالا می‌رود و وضعیت پرداخت دوباره محاسبه می‌شود.
     */
    public void addItem(InvoiceItem item) {
        if (isClosed()) {
            throw new IllegalStateException(
                    "این صورت‌حساب پس از ترخیص بیمار بسته شده و قابل تغییر نیست؛ "
                            + "برای خدمات جدید صورت‌حساب تازه باز کنید.");
        }
        if (status == InvoiceStatus.CANCELLED) {
            throw new IllegalStateException("cancelled invoice cannot be modified");
        }
        if (item == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        items.add(item);
        item.setInvoice(this);
        if (status != InvoiceStatus.DRAFT) {
            updatePaymentStatus();
        }
    }

    public void removeItem(InvoiceItem item) {
        requireDraft();
        if (items.remove(item)) {
            item.setInvoice(null);
        }
    }

    /** نهایی کردن صورت‌حساب؛ بعد از این اقلام تغییر نمی‌کنند. */
    public void issue() {
        requireDraft();
        if (items.isEmpty()) {
            throw new IllegalStateException("cannot issue an invoice without items");
        }
        status = InvoiceStatus.ISSUED;
    }

    /**
     * بازگشایی صورت‌حساب لغوشده.
     * چون هر بیمار فقط یک صورت‌حساب دارد، برای ادامه‌ی کار روی همان ردیف
     * (و نه ساخت صورت‌حساب تازه) صورت‌حساب لغوشده بازگشایی می‌شود.
     * <ul>
     *   <li>بدون پرداخت → به DRAFT برمی‌گردد (کاملاً قابل ویرایش).</li>
     *   <li>با پرداخت → به وضعیتِ متناسب با پرداخت‌ها برمی‌گردد
     *       (ISSUED / PARTIALLY_PAID / PAID). «پیش‌نویسِ دارای پرداخت» معنی ندارد،
     *       پس هرگز DRAFT نمی‌شود؛ پرداخت‌ها هم حفظ می‌شوند.</li>
     * </ul>
     */
    public void reopen() {
        if (status != InvoiceStatus.CANCELLED) {
            throw new IllegalStateException("only a cancelled invoice can be reopened");
        }
        if (payments.isEmpty()) {
            status = InvoiceStatus.DRAFT;
            return;
        }
        status = InvoiceStatus.ISSUED;   // وضعیت موقت تا updatePaymentStatus اجازه‌ی محاسبه داشته باشد
        updatePaymentStatus();
    }

    /** آیا صورت‌حساب با ترخیص بیمار بسته شده است؟ (فقط مشاهده) */
    public boolean isClosed() {
        return closedAt != null;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    /**
     * بستن صورت‌حساب بعد از ترخیص بیمار. فقط صورت‌حسابِ کاملاً تسویه‌شده بسته می‌شود
     * تا هیچ سند مالیِ ناتمام بسته نشود.
     */
    public void close() {
        if (isClosed()) {
            throw new IllegalStateException("این صورت‌حساب قبلاً بسته شده است.");
        }
        if (status != InvoiceStatus.PAID) {
            throw new IllegalStateException("فقط صورت‌حساب کاملاً پرداخت‌شده بسته می‌شود.");
        }
        this.closedAt = LocalDateTime.now();
    }

    /** لغو صورت‌حساب؛ صورت‌حسابِ دارای پرداخت لغو نمی‌شود (نیاز به فرایند بازپرداخت دارد). */
    public void cancel() {
        if (status == InvoiceStatus.CANCELLED) {
            throw new IllegalStateException("invoice is already cancelled");
        }
        if (!payments.isEmpty()) {
            throw new IllegalStateException("invoice with payments cannot be cancelled");
        }
        status = InvoiceStatus.CANCELLED;
    }

    // ---------- پرداخت ----------

    /** آیا پرداخت در وضعیت فعلی پذیرفته می‌شود؟ (قانون در یک‌جا) */
    public boolean isPayable() {
        return status == InvoiceStatus.ISSUED || status == InvoiceStatus.PARTIALLY_PAID;
    }

    public void addPayment(Payment payment) {
        if (!isPayable()) {
            throw new IllegalStateException("payments are not accepted when status is " + status);
        }
        if (payment == null) {
            throw new IllegalArgumentException("payment must not be null");
        }
        BigDecimal remaining = calculateRemainingAmount();
        if (payment.getAmount().compareTo(remaining) > 0) {
            throw new InsufficientPaymentException(payment.getAmount(), remaining);
        }
        payments.add(payment);
        payment.setInvoice(this);
        updatePaymentStatus();
    }

    // ---------- محاسبات ----------

    public BigDecimal calculateTotalAmount() {
        BigDecimal total = BigDecimal.ZERO;
        for (InvoiceItem item : items) {
            total = total.add(item.calculateTotalPrice());
        }
        return total;
    }

    public BigDecimal calculatePaidAmount() {
        BigDecimal paid = BigDecimal.ZERO;
        for (Payment payment : payments) {
            paid = paid.add(payment.getAmount());
        }
        return paid;
    }

    public BigDecimal calculateRemainingAmount() {
        return calculateTotalAmount().subtract(calculatePaidAmount());
    }

    public void updatePaymentStatus() {
        if (status == InvoiceStatus.DRAFT || status == InvoiceStatus.CANCELLED) {
            throw new IllegalStateException("no payment status when invoice is " + status);
        }
        BigDecimal remaining = calculateRemainingAmount();
        if (remaining.signum() <= 0) {
            status = InvoiceStatus.PAID;
        } else if (calculatePaidAmount().signum() > 0) {
            status = InvoiceStatus.PARTIALLY_PAID;
        } else {
            status = InvoiceStatus.ISSUED;
        }
    }

    /**
     * بازمحاسبه‌ی وضعیت پرداخت بعد از تغییر مبلغ (مثلاً هزینه‌ی اقامت که با مشاهده‌ی
     * صورت‌حساب به‌روز می‌شود). روی پیش‌نویس و لغوشده معنی ندارد، پس بی‌صدا رد می‌شود.
     */
    public void recalculatePaymentStatus() {
        if (status == InvoiceStatus.DRAFT || status == InvoiceStatus.CANCELLED) {
            return;
        }
        updatePaymentStatus();
    }

    private void requireDraft() {
        if (status != InvoiceStatus.DRAFT) {
            throw new IllegalStateException("invoice is not a draft; items cannot be modified");
        }
    }

    // ---------- Getter ----------

    public Long getId() {
        return id;
    }

    public Patient getPatient() {
        return patient;
    }

    public LocalDateTime getIssueDate() {
        return issueDate;
    }

    public InvoiceStatus getStatus() {
        return status;
    }

    public List<InvoiceItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Payment> getPayments() {
        return Collections.unmodifiableList(payments);
    }

    @Override
    public String toString() {
        return "Invoice{id=" + id + ", status=" + status + "}";
    }
}