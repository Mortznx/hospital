package com.morteza.hospital.dto;

import com.morteza.hospital.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentResponseDTO(
        Long id,
        Long invoiceId,
        String patientName,
        BigDecimal amount,
        LocalDateTime paymentDate,
        PaymentMethod paymentMethod,
        String transactionReference) {
}