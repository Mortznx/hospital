package com.morteza.hospital.exception;

public class AppointmentConflictException extends BusinessRuleException {

    public AppointmentConflictException(String message) {
        super(message);
    }
}