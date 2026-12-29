package com.morteza.hospital.dto;

import com.morteza.hospital.dto.*;
import java.math.BigDecimal;

public record InvoiceItemResponseDTO(
        Long id,
        String description,
        Integer quantity,
        com.morteza.hospital.enums.ChargeSource source,
        BigDecimal unitPrice,
        BigDecimal totalPrice) {
}