package com.morteza.hospital.exception;

//
public class InvalidPasswordException extends BusinessRuleException {
    public InvalidPasswordException(String message) {
        super(message);
    }
}