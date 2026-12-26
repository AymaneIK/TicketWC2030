package com.university.ticketbooking.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record RoomRequest(
        @NotBlank(message = "Le nom est obligatoire") String name,
        @Min(value = 1, message = "Au moins 1 rangee") @Max(value = 26, message = "26 rangees maximum") int rows,
        @Min(value = 1, message = "Au moins 1 place par rangee") @Max(value = 50, message = "50 places maximum par rangee") int seatsPerRow) {
}
