package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.EventSeat;
import com.university.ticketbooking.model.SeatStatus;

import java.math.BigDecimal;

/** Une place d'un evenement : c'est son id (eventSeatId) qu'on envoie pour reserver. */
public record EventSeatResponse(Long id, String rowLabel, int seatNumber, String label,
                                SeatStatus status, BigDecimal price) {

    public static EventSeatResponse from(EventSeat es) {
        return new EventSeatResponse(es.getId(), es.getSeat().getRowLabel(), es.getSeat().getSeatNumber(),
                es.getSeat().getLabel(), es.getStatus(), es.getPrice());
    }
}
