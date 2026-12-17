package com.apac.claims.common;

/** The action does not fit the current state (409). */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) { super(message); }
}
