package com.morteza.hospital.exception;

import java.math.BigDecimal;
import java.util.Objects;

/** مبلغ پرداختی از مبلغ باقی‌مانده‌ی صورت‌حساب بیشتر است. */
public class InsufficientPaymentException extends BusinessRuleException {

    private final BigDecimal paymentAmount;
    private final BigDecimal remainingAmount;

    public InsufficientPaymentException(BigDecimal paymentAmount, BigDecimal remainingAmount) {
        super("مبلغ پرداخت (" + Objects.requireNonNull(paymentAmount).toPlainString()
                + ") از مبلغ باقی‌مانده‌ی صورت‌حساب ("
                + Objects.requireNonNull(remainingAmount).toPlainString() + ") بیشتر است.");
        this.paymentAmount = paymentAmount;
        this.remainingAmount = remainingAmount;
    }

    public BigDecimal getPaymentAmount() {
        return paymentAmount;
    }

    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }
}