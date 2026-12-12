package com.hospital.exception;

/**
 * Thrown when a requested hospital entity cannot be found.
 */
public class EntityNotFoundException extends HospitalException {
    public EntityNotFoundException(String message) {
        super(message);
    }
}
