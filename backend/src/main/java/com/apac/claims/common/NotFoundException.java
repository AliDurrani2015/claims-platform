package com.apac.claims.common;

/** Missing, or not visible to the caller (404). */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}
