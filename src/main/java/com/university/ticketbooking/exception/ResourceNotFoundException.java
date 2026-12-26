package com.university.ticketbooking.exception;

/** Ressource introuvable (sera transformee en HTTP 404 a l'etape 5). */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
