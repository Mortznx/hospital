package com.morteza.hospital.service;

import com.morteza.hospital.dto.InvoiceItemDTO;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.InvoiceItem;
import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.entity.Patient;
import com.morteza.hospital.exception.ResourceNotFoundException;
import com.morteza.hospital.repository.InvoiceRepository;
import com.morteza.hospital.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.math.BigDecimal;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final PatientRepository patientRepository;

    public InvoiceService(InvoiceRepository invoiceRepository, PatientRepository patientRepository) {
        this.invoiceRepository = invoiceRepository;
        this.patientRepository = patientRepository;
    }

    @Transactional
    public Invoice createInvoice(Long patientId) {
        Patient patient = patientRepository.findById(Ids.require(patientId, "patientId"))
                .orElseThrow(() -> new ResourceNotFoundException("Patient", patientId));
        return invoiceRepository.save(new Invoice(patient));
    }

    public Invoice getInvoiceById(Long id) {
        return invoiceRepository.findById(Ids.require(id, "id"))
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
    }

    public List<Invoice> getPatientInvoices(Long patientId) {
        if (!patientRepository.existsById(Ids.require(patientId, "patientId"))) {
            throw new ResourceNotFoundException("Patient", patientId);
        }
        return invoiceRepository.findByPatientId(patientId);
    }

    @Transactional
    public Invoice addInvoiceItem(Long invoiceId, InvoiceItemDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("item must not be null");
        }
        Invoice invoice = getInvoiceById(invoiceId);
        // سازنده قلم ورودی را اعتبارسنجی می‌کند و addItem فقط در DRAFT اجازه می‌دهد
        invoice.addItem(new InvoiceItem(dto.description(), dto.quantity(), dto.unitPrice()));
        return invoice;
    }

    @Transactional
    public Invoice removeInvoiceItem(Long invoiceId, Long itemId) {
        Invoice invoice = getInvoiceById(invoiceId);
        Ids.require(itemId, "itemId");
        InvoiceItem item = invoice.getItems().stream()
                .filter(i -> itemId.equals(i.getId()))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("InvoiceItem", itemId));
        invoice.removeItem(item);
        return invoice;
    }

    public BigDecimal calculateInvoiceTotal(Long invoiceId) {
        return getInvoiceById(invoiceId).calculateTotalAmount();
    }

    /** اضافه‌ی من: نهایی کردن صورت‌حساب (DRAFT به ISSUED). */
    @Transactional
    public Invoice issueInvoice(Long invoiceId) {
        Invoice invoice = getInvoiceById(invoiceId);
        invoice.issue();
        return invoice;
    }

    @Transactional
    public Invoice cancelInvoice(Long invoiceId) {
        Invoice invoice = getInvoiceById(invoiceId);
        invoice.cancel(); // متد cancel() همان است که برای CANCELLED نوشتیم
        return invoice;
    }
    
    public Page<Invoice> getAllInvoices(Pageable pageable) {
        return invoiceRepository.findAll(pageable);
    }

    public List<Invoice> getInvoicesByStatus(InvoiceStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status must not be null");
        }
        return invoiceRepository.findByStatus(status);
    }
}