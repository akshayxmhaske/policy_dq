package com.policydq.parsers;

/**
 * Exception thrown when data parsing fails.
 */
public class DataParseException extends RuntimeException {

    public DataParseException(String message) {
        super(message);
    }

    public DataParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
