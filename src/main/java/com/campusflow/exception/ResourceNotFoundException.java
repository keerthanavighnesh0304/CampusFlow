package com.campusflow.exception;

/**
 * Thrown when a requested student, admin, event, or registration cannot be found.
 */
public class ResourceNotFoundException extends CampusFlowException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
