package com.hospital.exception;

/**
 * Wraps JDBC / SQL persistence failures.
 */
public class DataAccessException extends HospitalException {
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public DataAccessException(String message) {
        super(message);
    }
}
