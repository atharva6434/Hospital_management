package com.hospital.exception;

/**
 * Base runtime exception for domain and application errors in the Hospital Management System.
 */
public class HospitalException extends RuntimeException {
    public HospitalException(String message) {
        super(message);
    }

    public HospitalException(String message, Throwable cause) {
        super(message, cause);
    }
}
