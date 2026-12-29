package com.morteza.hospital.dto;

import com.morteza.hospital.dto.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InvoiceItemDTO(
        @NotBlank @Size(max = 200) String description,
        @NotNull @Positive Integer quantity,
        @NotNull @DecimalMin("0.0") @Digits(integer = 10, fraction = 2) BigDecimal unitPrice) {
}