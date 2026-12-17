package com.apac.claims.common;

/** The caller is known but lacks the authority (403). */
public class NotAllowedException extends RuntimeException {
    public NotAllowedException(String message) { super(message); }
}
