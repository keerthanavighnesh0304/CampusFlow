package com.campusflow.exception;

/**
 * Thrown when login credentials are invalid.
 */
public class AuthenticationException extends CampusFlowException {

    public AuthenticationException(String message) {
        super(message);
    }
}
