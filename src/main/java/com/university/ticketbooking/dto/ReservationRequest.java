package com.university.ticketbooking.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/** eventSeatIds = ids des EventSeat (voir EventSeatResponse.id), pas des Seat. */
public record ReservationRequest(
        @NotNull(message = "L'utilisateur est obligatoire") Long userId,
        @NotNull(message = "L'evenement est obligatoire") Long eventId,
        @NotEmpty(message = "Selectionnez au moins une place") List<Long> eventSeatIds) {
}
