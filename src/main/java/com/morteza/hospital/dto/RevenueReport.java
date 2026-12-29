package com.morteza.hospital.dto;

import com.morteza.hospital.enums.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

//
public record RevenueReport(LocalDate startDate, LocalDate endDate,
                            BigDecimal totalRevenue, long paymentCount,
                            Map<PaymentMethod, BigDecimal> revenueByMethod) {
}