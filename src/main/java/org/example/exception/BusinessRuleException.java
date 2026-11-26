package org.example.exception;

/** Thrown when a request is well-formed but violates a business rule (e.g. not enough stock). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
