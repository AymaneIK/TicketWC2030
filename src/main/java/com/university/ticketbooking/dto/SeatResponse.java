package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.Seat;

public record SeatResponse(Long id, String rowLabel, int seatNumber, String label) {

    public static SeatResponse from(Seat seat) {
        return new SeatResponse(seat.getId(), seat.getRowLabel(), seat.getSeatNumber(), seat.getLabel());
    }
}
