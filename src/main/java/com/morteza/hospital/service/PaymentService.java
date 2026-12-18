package com.morteza.hospital.service;

import com.morteza.hospital.dto.PaymentDTO;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.Payment;
import com.morteza.hospital.exception.DuplicateResourceException;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.InvoiceRepository;
import com.morteza.hospital.repository.PaymentRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final InvoiceService invoiceService;

    public PaymentService(PaymentRepository paymentRepository,
                          InvoiceRepository invoiceRepository,
                          InvoiceService invoiceService) {
        this.paymentRepository = paymentRepository;
        this.invoiceRepository = invoiceRepository;
        this.invoiceService = invoiceService;
    }

    @Transactional
    public Payment makePayment(PaymentDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("dto must not be null");
        }
        // قفل صورت‌حساب: پرداخت‌های هم‌زمان پشت‌سر هم اجرا می‌شوند و هر کدام مانده‌ی واقعی را می‌بیند
        Invoice invoice = invoiceRepository.findWithLockById(Ids.require(dto.invoiceId(), "invoiceId"))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", dto.invoiceId()));

        // سازنده: مبلغ مثبت، روش پرداخت و لزوم شماره پیگیری را بررسی می‌کند
        Payment payment = new Payment(dto.amount(), dto.paymentMethod(), dto.transactionReference());

        String reference = payment.getTransactionReference();
        if (reference != null && paymentRepository.existsByTransactionReference(reference)) {
            throw new DuplicateResourceException("a payment with this transaction reference already exists");
        }

        // وضعیت صورت‌حساب (نه DRAFT/PAID/CANCELLED)، سقف مبلغ باقی‌مانده و به‌روزرسانی وضعیت
        invoice.addPayment(payment);
        Payment saved;
        try {
            saved = paymentRepository.save(payment);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateResourceException("a payment with this transaction reference already exists");
        }
        // اگر بیمار قبلاً ترخیص شده و این پرداخت، صورت‌حساب را تسویه کرد: مراجعه تمام است
        invoiceService.closePaidInvoicesIfOutOfCare(invoice.getPatient().getId());
        return saved;
    }

    public Payment getPaymentById(Long id) {
        return paymentRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Payment", id));
    }

    public List<Payment> getInvoicePayments(Long invoiceId) {
        if (!invoiceRepository.existsById(Ids.require(invoiceId, "invoiceId"))) {
            throw new ResourceNotFoundException("Invoice", invoiceId);
        }
        return paymentRepository.findByInvoiceId(invoiceId);
    }

    public BigDecimal getTotalPaidAmount(Long invoiceId) {
        Invoice invoice = invoiceRepository.findById(Ids.require(invoiceId, "invoiceId"))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", invoiceId));
        return invoice.calculatePaidAmount();
    }
}