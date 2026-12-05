package com.morteza.hospital.dto;

import java.math.BigDecimal;

public record InvoiceItemResponseDTO(
        Long id,
        String description,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal totalPrice) {
}