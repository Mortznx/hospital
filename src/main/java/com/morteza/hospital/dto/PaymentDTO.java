package com.morteza.hospital.dto;

import com.morteza.hospital.enums.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record PaymentDTO(
        @NotNull Long invoiceId,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) @Digits(integer = 10, fraction = 2) BigDecimal amount,
        @NotNull PaymentMethod paymentMethod,
        @Size(max = 50) String transactionReference) {
}