package com.morteza.hospital.exception;

/** بستری یا انتقال به تختی که اشغال یا در حال تعمیر است. */
public class BedUnavailableException extends BusinessRuleException {

    public BedUnavailableException() {
        super("تخت انتخاب‌شده در حال حاضر قابل استفاده نیست.");
    }
}