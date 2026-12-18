package com.morteza.hospital.mapper;

import com.morteza.hospital.dto.InvoiceItemResponseDTO;
import com.morteza.hospital.dto.InvoiceResponseDTO;
import com.morteza.hospital.dto.PaymentResponseDTO;
import com.morteza.hospital.entity.Invoice;
import com.morteza.hospital.entity.InvoiceItem;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InvoiceMapper {

    private final PaymentMapper paymentMapper;

    public InvoiceMapper(PaymentMapper paymentMapper) {
        this.paymentMapper = paymentMapper;
    }

    /** مبالغ از اقلام و پرداخت‌ها محاسبه می‌شوند؛ هیچ مبلغی ذخیره نشده است. */
    public InvoiceResponseDTO toResponse(Invoice i) {
        List<InvoiceItemResponseDTO> items = i.getItems().stream().map(this::toItem).toList();
        List<PaymentResponseDTO> payments = i.getPayments().stream().map(paymentMapper::toResponse).toList();
        return new InvoiceResponseDTO(
                i.getId(), i.getPatient().getId(), i.getPatient().getFullName(),
                i.getIssueDate(), i.getStatus(),
                i.calculateTotalAmount(), i.calculatePaidAmount(), i.calculateRemainingAmount(),
                i.isPayable(), i.getClosedAt(), items, payments);
    }

    private InvoiceItemResponseDTO toItem(InvoiceItem item) {
        return new InvoiceItemResponseDTO(
                item.getId(), item.getDescription(), item.getQuantity(),
                item.getSource(), item.getUnitPrice(), item.calculateTotalPrice());
    }
}