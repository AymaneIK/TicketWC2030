package com.university.ticketbooking.exception;

/** Regle metier violee (sera transformee en HTTP 409 / 400 a l'etape 5). */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
