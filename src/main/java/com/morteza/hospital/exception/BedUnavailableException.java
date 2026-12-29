package com.morteza.hospital.exception;

public class BedUnavailableException extends BusinessRuleException {

    public BedUnavailableException() {
        super("تخت انتخاب‌شده در حال حاضر قابل استفاده نیست.");
    }
}