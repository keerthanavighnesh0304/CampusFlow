package com.campusflow.exception;

/**
 * Base runtime exception for all domain and business-rule errors in CampusFlow.
 */
public class CampusFlowException extends RuntimeException {

    public CampusFlowException(String message) {
        super(message);
    }

    public CampusFlowException(String message, Throwable cause) {
        super(message, cause);
    }
}
