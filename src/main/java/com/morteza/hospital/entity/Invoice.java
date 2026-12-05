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
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * صورت‌حساب بیمار. مبلغ کل/پرداخت‌شده/باقی‌مانده ذخیره نمی‌شوند،
 * از اقلام و پرداخت‌ها محاسبه می‌شوند.
 */
@Entity
@Table(name = "invoices")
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

    // ---------- مدیریت اقلام (فقط در DRAFT) ----------

    public void addItem(InvoiceItem item) {
        requireDraft();
        if (item == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        items.add(item);
        item.setInvoice(this);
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