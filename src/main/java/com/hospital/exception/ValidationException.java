package com.hospital.exception;

/**
 * Thrown when input validation or business invariants fail.
 */
public class ValidationException extends HospitalException {
    public ValidationException(String message) {
        super(message);
    }
}
