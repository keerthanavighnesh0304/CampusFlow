package com.campusflow.exception;

/**
 * Thrown when a database connectivity, SQL execution, or transaction error occurs.
 */
public class DataAccessException extends CampusFlowException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
