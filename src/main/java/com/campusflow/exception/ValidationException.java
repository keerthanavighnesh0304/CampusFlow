package com.campusflow.exception;

/**
 * Thrown when user input or business state fails validation rules.
 */
public class ValidationException extends CampusFlowException {

    public ValidationException(String message) {
        super(message);
    }
}
