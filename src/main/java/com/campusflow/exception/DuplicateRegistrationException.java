package com.campusflow.exception;

/**
 * Thrown when a student attempts to register more than once for the same event.
 */
public class DuplicateRegistrationException extends CampusFlowException {

    public DuplicateRegistrationException(String message) {
        super(message);
    }
}
