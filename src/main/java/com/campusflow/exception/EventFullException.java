package com.campusflow.exception;

/**
 * Thrown when an event has reached its maximum participant capacity.
 */
public class EventFullException extends CampusFlowException {

    public EventFullException(String message) {
        super(message);
    }
}
