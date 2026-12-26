package com.university.ticketbooking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** startDateTime au format ISO : 2027-01-15T20:00:00 */
public record EventRequest(
        @NotBlank(message = "Le titre est obligatoire") String title,
        @Size(max = 1000, message = "Description trop longue (1000 caracteres maximum)") String description,
        @NotNull(message = "La date de debut est obligatoire") LocalDateTime startDateTime,
        @NotNull(message = "La salle est obligatoire") Long roomId,
        @NotNull(message = "Le prix est obligatoire") @PositiveOrZero(message = "Le prix doit etre positif ou nul") BigDecimal price) {
}
