package com.university.ticketbooking.dto;

import com.university.ticketbooking.model.ReservationItem;

import java.math.BigDecimal;

public record ReservationItemResponse(Long id, Long eventSeatId, String seatLabel,
                                      BigDecimal price, String ticketCode) {

    public static ReservationItemResponse from(ReservationItem item) {
        return new ReservationItemResponse(
                item.getId(),
                item.getEventSeat().getId(),
                item.getEventSeat().getSeat().getLabel(),
                item.getPrice(),
                item.getTicket() == null ? null : item.getTicket().getCode());
    }
}
