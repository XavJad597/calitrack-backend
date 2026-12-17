package com.calitrack.food.off;

/** Open Food Facts could not answer right now (timeout, error, rate limit); not cached, safe to retry. */
public class OffUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public OffUnavailableException(String message) {
        super(message);
    }

    public OffUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
