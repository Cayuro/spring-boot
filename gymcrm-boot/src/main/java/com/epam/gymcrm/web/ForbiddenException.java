package com.epam.gymcrm.web;

/**
 * Thrown when an authenticated user attempts to access a resource owned by another user (403).
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) {
        super(message);
    }
}
