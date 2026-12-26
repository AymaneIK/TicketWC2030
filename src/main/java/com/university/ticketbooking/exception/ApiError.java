package com.university.ticketbooking.exception;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

/** Corps JSON renvoye pour toutes les erreurs de l'API. */
public record ApiError(int status, String error, String message, LocalDateTime timestamp) {

    public static ApiError of(HttpStatus status, String message) {
        return new ApiError(status.value(), status.getReasonPhrase(), message, LocalDateTime.now());
    }
}
