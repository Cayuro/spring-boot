package com.epam.gymcrm.services;

/**
 * Thrown when a requested resource (by username or id) does not exist.
 * Extends IllegalArgumentException for backwards compatibility while allowing the REST layer to return 404.
 */
public class NotFoundException extends IllegalArgumentException {
    public NotFoundException(String message) {
        super(message);
    }
}
