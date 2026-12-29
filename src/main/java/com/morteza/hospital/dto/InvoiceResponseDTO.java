package com.morteza.hospital.dto;

import com.morteza.hospital.enums.InvoiceStatus;
import com.morteza.hospital.dto.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceResponseDTO(
        Long id,
        Long patientId,
        String patientName,
        LocalDateTime issueDate,
        InvoiceStatus status,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal remainingAmount,
        boolean payable,
        LocalDateTime closedAt,
        List<InvoiceItemResponseDTO> items,
        List<PaymentResponseDTO> payments) {
}