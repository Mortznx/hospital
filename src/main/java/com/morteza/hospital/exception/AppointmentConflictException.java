package com.morteza.hospital.exception;

/** زمان نوبت با نوبت دیگری (پزشک یا بیمار) تداخل دارد. */
public class AppointmentConflictException extends BusinessRuleException {

    public AppointmentConflictException(String message) {
        super(message);
    }
}