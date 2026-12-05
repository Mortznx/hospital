package com.morteza.hospital.exception;

/** ثبت اطلاعات تکراری؛ مثلاً دو بیمار با کد ملی یکسان. */
public class DuplicateResourceException extends BusinessRuleException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}