package org.example.exception;

/** Thrown when a requested product, inventory record or sale does not exist. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
