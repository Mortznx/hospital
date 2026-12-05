package com.morteza.hospital.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.morteza.hospital.enums.PaymentMethod;
/**
 * پرداخت ثبت‌شده برای یک صورت‌حساب. تغییرناپذیر است:
 * هیچ setter، متد تغییر مبلغ یا حذفی ندارد (سوابق مالی باید قابل پیگیری بمانند).
 */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id", nullable = false, updatable = false)
    private Invoice invoice;

    @Column(nullable = false, updatable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_date", nullable = false, updatable = false)
    private LocalDateTime paymentDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, updatable = false, length = 20)
    private PaymentMethod paymentMethod;

    /** شماره پیگیری؛ برای پرداخت نقدی می‌تواند خالی باشد. */
    @Column(name = "transaction_reference", unique = true, updatable = false, length = 50)
    private String transactionReference;

    /** الزامی برای JPA */
    protected Payment() {
    }

    /** صورت‌حساب از طریق Invoice.addPayment(...) وصل می‌شود. */
    public Payment(BigDecimal amount, PaymentMethod paymentMethod, String transactionReference) {
        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be positive");
        }
        if (paymentMethod == null) {
            throw new IllegalArgumentException("paymentMethod must not be null");
        }

        String reference = (transactionReference == null || transactionReference.isBlank())
            ? null
            : transactionReference.trim();

        if (paymentMethod != PaymentMethod.CASH && reference == null) {
            throw new IllegalArgumentException("transactionReference is required for non-cash payments");
        }

        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.transactionReference = reference;
        this.paymentDate = LocalDateTime.now();
    }

    // ---------- منطق دامنه ----------

    public String getPaymentDetails() {
        return "Payment #" + id
                + " | amount=" + amount
                + " | method=" + paymentMethod
                + " | date=" + paymentDate
                + " | ref=" + (transactionReference != null ? transactionReference : "-");
    }

    /** فقط برای هماهنگی دوطرفه رابطه توسط Invoice (package-private). */
    void setInvoice(Invoice invoice) {
        this.invoice = invoice;
    }

    // ---------- Getter ----------

    public Long getId() { return id; }
    public Invoice getInvoice() { return invoice; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getPaymentDate() { return paymentDate; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getTransactionReference() { return transactionReference; }

    @Override
    public String toString() {
        return "Payment{id=" + id + ", amount=" + amount + ", method=" + paymentMethod + "}";
    }
}